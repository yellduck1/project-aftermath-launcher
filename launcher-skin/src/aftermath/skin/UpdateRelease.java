package aftermath.skin;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import java.util.*;

/** Signed release metadata. Uses Java's standard RSA/SHA-256 implementation. */
final class UpdateRelease {
    static final String REPOSITORY="yellduck1/project-aftermath-launcher";
    static final String CURRENT_VERSION=installedVersion();
    private static String installedVersion() {
        try(InputStream input=UpdateRelease.class.getResourceAsStream("/aftermath/release.version")) {
            if(input!=null){String value=new String(readBounded(input,128),StandardCharsets.US_ASCII).trim();versionParts(value);return value;}
        }catch(Exception ignored) { }
        return "1.2.0";
    }
    final String version,notes,sha256;
    final URL installer;
    final long size;
    private UpdateRelease(Properties values) throws Exception {
        if(!"1".equals(values.getProperty("format")))throw new IOException("Неизвестный формат обновления");
        version=values.getProperty("version","");versionParts(version);
        String url=values.getProperty("installer.url","");
        String expected="https://github.com/"+REPOSITORY+"/releases/download/v"+version+"/Project-Aftermath-Setup.exe";
        if(!expected.equals(url))throw new IOException("Недопустимый адрес установщика");
        installer=new URL(url);sha256=values.getProperty("installer.sha256","");
        if(!sha256.matches("[a-f0-9]{64}"))throw new IOException("Некорректная контрольная сумма");
        size=Long.parseLong(values.getProperty("installer.size","0"));
        if(size<1 || size>2147483648L)throw new IOException("Некорректный размер обновления");
        notes=values.getProperty("notes","Обновление Project Aftermath");
    }
    static UpdateRelease verify(byte[] manifest,byte[] signature,byte[] publicKey) throws Exception {
        Signature verifier=Signature.getInstance("SHA256withRSA");
        verifier.initVerify(KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(publicKey)));
        verifier.update(manifest);
        if(!verifier.verify(signature))throw new IOException("Подпись обновления не подтверждена");
        Properties values=new Properties();values.load(new InputStreamReader(new ByteArrayInputStream(manifest),StandardCharsets.UTF_8));
        return new UpdateRelease(values);
    }
    static UpdateRelease latest() throws Exception {
        String base="https://github.com/"+REPOSITORY+"/releases/latest/download/";
        byte[] manifest=read(new URL(base+"update.properties"),65536);
        byte[] signature=read(new URL(base+"update.properties.sig"),2048);
        try(InputStream key=UpdateRelease.class.getResourceAsStream("/aftermath/update-public-key.der")) {
            if(key==null)throw new IOException("Ключ обновлений отсутствует");
            return verify(manifest,signature,readBounded(key,4096));
        }
    }
    boolean newerThan(String installed) { return compare(version,installed)>0; }
    static int compare(String left,String right) {
        int[] a=versionParts(left),b=versionParts(right);
        for(int i=0;i<3;i++)if(a[i]!=b[i])return Integer.compare(a[i],b[i]);
        return 0;
    }
    static int[] versionParts(String version) {
        if(version==null || !version.matches("[0-9]{1,6}\\.[0-9]{1,6}\\.[0-9]{1,6}"))throw new IllegalArgumentException("Некорректная версия");
        String[] values=version.split("\\.");return new int[]{Integer.parseInt(values[0]),Integer.parseInt(values[1]),Integer.parseInt(values[2])};
    }
    static HttpURLConnection open(URL initial) throws IOException {
        URL current=initial;
        for(int redirects=0;redirects<7;redirects++) {
            String host=current.getHost().toLowerCase(Locale.ROOT);
            if(!"https".equals(current.getProtocol()) || current.getUserInfo()!=null || current.getPort()!=-1 && current.getPort()!=443 ||
                    !(host.equals("github.com") || host.endsWith(".githubusercontent.com")))throw new IOException("Недопустимый адрес обновления");
            HttpURLConnection connection=(HttpURLConnection)current.openConnection();
            connection.setInstanceFollowRedirects(false);connection.setConnectTimeout(15000);connection.setReadTimeout(30000);
            connection.setRequestProperty("User-Agent","Project-Aftermath/"+CURRENT_VERSION);
            int status=connection.getResponseCode();
            if(status==200)return connection;
            String next=connection.getHeaderField("Location");connection.disconnect();
            if(status>=300 && status<400 && next!=null){current=new URL(current,next);continue;}
            throw new IOException(status==404?"Выпуск обновления ещё не опубликован":"Сервер обновлений: HTTP "+status);
        }
        throw new IOException("Слишком много перенаправлений");
    }
    static byte[] read(URL url,int max) throws IOException {
        HttpURLConnection connection=open(url);
        try(InputStream input=connection.getInputStream()){return readBounded(input,max);}finally{connection.disconnect();}
    }
    static byte[] readBounded(InputStream input,int max) throws IOException {
        ByteArrayOutputStream output=new ByteArrayOutputStream();byte[] buffer=new byte[8192];int count;
        while((count=input.read(buffer))!=-1){if(output.size()+count>max)throw new IOException("Превышен допустимый размер данных");output.write(buffer,0,count);}
        return output.toByteArray();
    }
    interface Progress { void received(long bytes,long total) throws IOException; }
    Path download(Path folder,Progress progress) throws Exception {
        Files.createDirectories(folder);
        Path partial=folder.resolve("Project-Aftermath-Setup-"+version+".exe.part");
        Path complete=folder.resolve("Project-Aftermath-Setup-"+version+".exe");
        MessageDigest digest=MessageDigest.getInstance("SHA-256");long received=0;
        HttpURLConnection connection=open(installer);
        try(InputStream input=connection.getInputStream();OutputStream output=Files.newOutputStream(partial)) {
            byte[] buffer=new byte[131072];int count;
            while((count=input.read(buffer))!=-1) {
                received+=count;if(received>size)throw new IOException("Размер установщика не совпадает");
                digest.update(buffer,0,count);output.write(buffer,0,count);progress.received(received,size);
            }
        } catch(Exception failure){Files.deleteIfExists(partial);throw failure;}finally{connection.disconnect();}
        StringBuilder hex=new StringBuilder();for(byte value:digest.digest())hex.append(String.format(Locale.ROOT,"%02x",value&255));
        if(received!=size || !sha256.equals(hex.toString())){Files.deleteIfExists(partial);throw new IOException("Проверка установщика не пройдена");}
        Files.move(partial,complete,StandardCopyOption.REPLACE_EXISTING);return complete;
    }
}
