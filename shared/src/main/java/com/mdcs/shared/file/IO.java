package com.mdcs.shared.file;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Objects;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mdcs.shared.utils.SysUtils;

/**
 * Just an interface to handle file read and write operations.
 * 
 * IO can be divided into 2 categories depending on the file. If the file is a Template (i.e., a
 * MDCS application file), then it is handled through the template object. In other cases, it is
 * treated as simple file.
 */

public class IO {

    /**
     * Data is read as byte[] and wrote to file as byte[] in this class. It was intentional.
     * This will make the responsibiity of this class to just read and write data, but not to
     * handle castings.
     * 
     * In future, possibly we might end up adding another method to read and write binary data
     * for images, pdf etc.
     */

    /**
     * File IO for Template files.
     */
    
    public static class Template{

        public static <T extends DTO.Template<T>> void read(T tem)
        throws IOException{
            Objects.requireNonNull(tem, "Expected template object cannot be null.");
            Path path = Paths.get(tem.getPath());

            if (!Files.exists(path))
                throw new FileNotFoundException("File '" + tem.getPath() + "' not found");

            tem.getSerpar().parse(Files.readAllBytes(path), tem);
        }

        public static <T extends DTO.Template<T>> void write(T tem)
        throws IOException{
            Objects.requireNonNull(tem, "Expected template object cannot be null.");
            Path path = Paths.get(tem.getPath());

            Files.write(path, tem.getSerpar().serialize(tem));
        }

        public static <T extends DTO.Template<T>> boolean exists(T tem){
            Objects.requireNonNull(tem, "Expected template object cannot be null.");
            return Files.exists(Paths.get(tem.getPath()));
        }
    }

    /**
     * File IO for simple (any) files.
     */

    public static class Simple{
        
        public static byte[] read(String p)
        throws IOException{
            Objects.requireNonNull(p, "Expected file path cannot be null.");
            Path path = Paths.get(p); // throws InvalidPathException

            if (!Files.exists(path))
                throw new FileNotFoundException("File '" + path + "' not found");

            return Files.readAllBytes(path);
        }

        public static void write(String p, byte[] content)
        throws IOException{
            Objects.requireNonNull(p, "Expected file path cannot be null.");
            Path path = Paths.get(p);
            Files.write(path, content);
        }

        public static boolean exists(String path){ return Files.exists(Paths.get(path)); }
    }

    public static class Utils{
        private static final ObjectMapper mapper = new ObjectMapper();

        public static void makedirs(){
            String app_dir = SysUtils.getDataDir();

            new File(app_dir, "app").mkdirs();
            new File(app_dir, "entity").mkdirs();
            new File(app_dir, "log").mkdirs();
            new File(app_dir, "plugin").mkdirs();
            new File(app_dir, "secret").mkdirs();
        }

        public static String toJson(Object obj)
        throws JsonProcessingException{ return mapper.writeValueAsString(obj); }

        public static <F> void toObject(String str, F obj)
        throws JsonProcessingException{ mapper.readerForUpdating(obj).readValue(str); }

        public static <F> F toObject(String str, Class<F> clazz)
        throws JsonProcessingException{ return mapper.readValue(str, clazz); }
    }
}
