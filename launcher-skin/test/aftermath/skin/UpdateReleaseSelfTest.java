package aftermath.skin;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;

public final class UpdateReleaseSelfTest {
    public static void main(String[] args) throws Exception {
        if(args.length==3) {
            UpdateRelease result=UpdateRelease.verify(Files.readAllBytes(Paths.get(args[0])),Files.readAllBytes(Paths.get(args[1])),Files.readAllBytes(Paths.get(args[2])));
            System.out.println("PASS: published manifest signature, version "+result.version+", bytes "+result.size);return;
        }
        KeyPairGenerator generator=KeyPairGenerator.getInstance("RSA");generator.initialize(2048);KeyPair pair=generator.generateKeyPair();
        byte[] valid=manifest("1.2.1","https://github.com/"+UpdateRelease.REPOSITORY+"/releases/download/v1.2.1/Project-Aftermath-Setup.exe","123");
        byte[] signature=sign(valid,pair);
        UpdateRelease release=UpdateRelease.verify(valid,signature,pair.getPublic().getEncoded());
        if(!release.newerThan("1.2.0") || release.newerThan("1.2.1") || UpdateRelease.compare("1.10.0","1.9.0")<=0)throw new AssertionError("Version comparison");
        byte[] changed=valid.clone();changed[changed.length-2]^=1;
        reject(()->UpdateRelease.verify(changed,signature,pair.getPublic().getEncoded()));
        byte[] wrongUrl=manifest("1.2.1","https://example.com/installer.exe","123");
        reject(()->UpdateRelease.verify(wrongUrl,sign(wrongUrl,pair),pair.getPublic().getEncoded()));
        byte[] oversized=manifest("1.2.1","https://github.com/"+UpdateRelease.REPOSITORY+"/releases/download/v1.2.1/Project-Aftermath-Setup.exe","9999999999");
        reject(()->UpdateRelease.verify(oversized,sign(oversized,pair),pair.getPublic().getEncoded()));
        reject(()->UpdateRelease.versionParts("1.2.1;command"));
        reject(()->UpdateRelease.readBounded(new ByteArrayInputStream(new byte[20]),10));
        System.out.println("PASS: signed manifest, modified-byte rejection, repository URL, version ordering, size limits.");
    }
    interface Checked {void run() throws Exception;}
    static void reject(Checked action) throws Exception {try{action.run();}catch(Exception expected){return;}throw new AssertionError("Invalid input accepted");}
    static byte[] sign(byte[] data,KeyPair pair) throws Exception {Signature signer=Signature.getInstance("SHA256withRSA");signer.initSign(pair.getPrivate());signer.update(data);return signer.sign();}
    static byte[] manifest(String version,String url,String size) {return ("format=1\nversion="+version+"\ninstaller.url="+url+"\ninstaller.sha256=0000000000000000000000000000000000000000000000000000000000000000\ninstaller.size="+size+"\nnotes=Fixture\n").getBytes(StandardCharsets.UTF_8);}
}
