package com.mdcs.shared.security;

import java.io.IOException;
import java.util.Base64;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import com.mdcs.shared.file.DTO;
import com.mdcs.shared.file.IO;

public class KeyManager {
    
    private static SecretKey generateKey(){
        try{
            KeyGenerator generator = KeyGenerator.getInstance("AES");
            generator.init(256);

            return generator.generateKey();
        } catch (Exception e){
            throw new RuntimeException(e);
        }
    }

    public static SecretKey getKey()
    throws IOException{
        DTO.Cikey cikey_obj = new DTO.Cikey();
        IO.Template.read(cikey_obj);
        String cikey = cikey_obj.cikey;

        if (cikey != null && !cikey.isEmpty()){
            byte[] decoded_key = Base64.getDecoder().decode(cikey);
            return new SecretKeySpec(decoded_key, 0, decoded_key.length, "AES");
        }

        SecretKey secret_key = generateKey();

        byte[] key_bytes = secret_key.getEncoded();
        cikey_obj.cikey = Base64.getEncoder().encodeToString(key_bytes);

        IO.Template.write(cikey_obj);

        return secret_key;
    }
}
