package com.mdcs.shared.fileio;

import static com.fasterxml.jackson.databind.SerializationFeature.INDENT_OUTPUT;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;

public class Parse {
    
    public static interface Parser<Template>{

        void parse(byte[] data, Template tem)
        throws IOException;

        byte[] serialize(Template tem)
        throws IOException;
    }

    public static class Json<Template> implements Parser<Template>{
        private ObjectMapper mapper = new ObjectMapper().enable(INDENT_OUTPUT);
        
        @Override
        public void parse(byte[] data, Template tem)
        throws IOException{ this.mapper.readerForUpdating(tem).readValue(data); }

        @Override
        public byte[] serialize(Template tem)
        throws IOException{ return this.mapper.writeValueAsBytes(tem); }
    }

    public static class Conf<Template> implements Parser<Template>{

        private static Object cast(String value, Class<?> type)
        throws IOException{

            try {

                if (type == String.class) return value;

                if (type == int.class || type == Integer.class)
                    return Integer.parseInt(value);

                if (type == boolean.class || type == Boolean.class)
                    return Boolean.parseBoolean(value);
                
                if (type == long.class || type == Long.class)
                    return Long.parseLong(value);

                if (type == double.class || type == Double.class)
                    return Double.parseDouble(value);

                throw new IOException("(.conf) Field type '" + type.getName() + "' is not supported");
            } catch (NumberFormatException e) {
                throw new IOException(
                    "Value '" + value + "' is invalid for field type: " + type.getName(), e
                );
            }
        }
        
        @Override
        public void parse(byte[] data, Template tem)
        throws IOException{
            String records[] = new String(data, StandardCharsets.UTF_8).split("\n");
            Map<String, String> datafields = new HashMap<>();

            for (String record : records){

                if (record.trim().isEmpty()) continue;

                String[] parts = record.split("=", 2);

                if (parts.length != 2)
                    throw new IOException("Invalid (.conf) record structure: " + record);

                datafields.put(parts[0].trim(), parts[1].trim());
            }

            Field fields[] = tem.getClass().getDeclaredFields();

            for (Field field : fields) {

                if (!datafields.containsKey(field.getName())) continue;
                
                field.setAccessible(true);
                    
                try {
                    field.set(tem, cast(datafields.get(field.getName()), field.getType()));
                } catch (IllegalAccessException e) {
                    throw new IOException("Failed to set field: " + field.getName(), e);
                }
            }
        }

        @Override
        public byte[] serialize(Template tem){ return null; }
    }
}
