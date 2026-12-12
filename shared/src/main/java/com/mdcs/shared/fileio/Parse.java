package com.mdcs.shared.fileio;

import static com.fasterxml.jackson.databind.SerializationFeature.INDENT_OUTPUT;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * There can be 3 different types of file formats: JSON, CONF and BIN; written by MDCS. This class
 * provides parsing and serialization methods for each of these formats.
 * 
 * JSON: (example.json) U know about it bro.
 * CONF: (example.conf) Contains bytes in the form of key=value pairs. Each record ends with a '\n'
 * BIN: (example) Yup, no file extension. Contains data in the binary format. Each record is
 *  separated by a '\n'. No key-value pairs, just values.
 */
public class Parse {
    
    public static interface Parser<Template>{

        void parse(byte[] data, Template tem)
        throws IOException;

        byte[] serialize(Template tem)
        throws IOException;
    }

    /**
     * JSON file parser and serializer for the given template.
     */
    public static class Json<Template> implements Parser<Template>{
        private ObjectMapper mapper = new ObjectMapper().enable(INDENT_OUTPUT);
        
        /**
         * Parsing requires a Template object to be passed, which will be updated with the parsed
         * data. Expects the template object to have public fields that match the keys in the JSON
         * data.
         * 
         * Unavailable fields in the Template object will be ignored.
         * Unavailable fields in the data will be defaulted.
         */
        @Override
        public void parse(byte[] data, Template tem)
        throws IOException{ this.mapper.readerForUpdating(tem).readValue(data); }

        /**
         * Serializes the given template object into a JSON byte array.
         */
        @Override
        public byte[] serialize(Template tem)
        throws IOException{ return this.mapper.writeValueAsBytes(tem); }
    }

    /**
     * CONF file parser and serializer for the given template.
     */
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
        
        /**
         * Go through the code, u'll get it.
         */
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

        /**
         * Nothing much to explain here dude. Just read the code.
         */
        @Override
        public byte[] serialize(Template tem)
        throws IOException {
            StringBuilder content = new StringBuilder();
            Field[] fields = tem.getClass().getDeclaredFields();

            for (Field field : fields) {
                field.setAccessible(true);

                try {
                    Object value = field.get(tem);
                    content.append(field.getName()).append("=").append(value).append("\n");
                } catch (IllegalAccessException e) {
                    throw new IOException("Failed to read field: " + field.getName(), e);
                }
            }

            return content.toString().getBytes(StandardCharsets.UTF_8);
        }
    }
}
