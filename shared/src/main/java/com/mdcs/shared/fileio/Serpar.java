package com.mdcs.shared.fileio;

import static com.fasterxml.jackson.databind.SerializationFeature.INDENT_OUTPUT;

import java.io.IOException;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * There can be 3 different types of file formats: JSON, CONF and BIN; written by MDCS. This class
 * provides serpar methods for each of these formats.
 * 
 * JSON: (example.json) U know about it bro.
 * CONF: (example.conf) Contains bytes in the form of key=value pairs. Each record ends with a '\n'
 * BIN: (example) Yup, no file extension. Contains data in the binary format. Each record is
 *  separated by a '\n'. No key-value pairs, just values.
 */
public class Serpar {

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
    
    public static interface TypeSerpar<Template>{
        
        /**
         * Parsing requires a Template object to be passed, which will be updated with the parsed
         * data.
         */
        void parse(byte[] data, Template tem) throws IOException;

        byte[] serialize(Template tem) throws IOException;
    }

    /**
     * JSON file serpar for the given template.
     */
    public static class Json<Template> implements TypeSerpar<Template>{
        private ObjectMapper mapper = new ObjectMapper().enable(INDENT_OUTPUT);

        /**
         * Expects the template object to have public fields that match the keys in the JSON data.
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
     * CONF file serpar for the given template.
     */
    public static class Conf<Template> implements TypeSerpar<Template>{
        
        /**
         * Go through the code, u'll get it.
         */
        @Override
        public void parse(byte[] data, Template tem)
        throws IOException{
            String content = new String(data, StandardCharsets.UTF_8);
            String records[] = content.isEmpty() ? new String[0] : content.split("\n");
            Map<String, String> datafields = new HashMap<>();

            for (String record : records){

                if (record.trim().isEmpty()) continue;

                String[] parts = record.split("=", 2);

                if (parts.length != 2)
                    throw new IOException(
                        "Invalid record structure for " + tem.getClass().getName() + ": " + record
                    );

                datafields.put(parts[0].trim(), parts[1].trim());
            }

            Field fields[] = tem.getClass().getDeclaredFields();

            for (Field field : fields) {

                if (!datafields.containsKey(field.getName())) continue;
                
                field.setAccessible(true);
                    
                try {
                    field.set(tem, cast(datafields.get(field.getName()), field.getType()));
                } catch (IllegalAccessException e) {
                    throw new IOException("Failed to parse data into " + field.getName(), e);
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
                    throw new IOException("Failed to serialize " + field.getName(), e);
                }
            }

            return content.toString().getBytes(StandardCharsets.UTF_8);
        }
    }

    /**
     * Below are 2 different BIN file serpars each with different parsing and serializing req.
     * 
     * Since a BIN file can contain only values, serpar includes how those values are parsed into
     * template object (as a string or collection of values) and serialization of corresponding
     * thing.
     */

    /**
     * Bins is short for Bin - String. It includes parsing of binary data into a single string and
     * serializing of the string back into binary data.
     */
    public static class Bins<Template> implements TypeSerpar<Template>{

        @Override
        public void parse(byte[] data, Template tem)
        throws IOException{
            String value = new String(data, StandardCharsets.UTF_8);

            /**
             * There is an important thing here, this parsin logic expects the template object to
             * have exactly one public field of whatever type.
             */

            Field target = null;

            for (Field field : tem.getClass().getDeclaredFields()) {

                if (Modifier.isPublic(field.getModifiers())) {

                    if (target != null)
                        throw new IOException("Multiple public fields found in " + tem.getClass().getName());

                    target = field;
                }
            }

            if (target == null)
                throw new IOException(
                    "Expected '" + tem.getClass().getName() + "' to have exactly 1 public field"
                );

            target.setAccessible(true);

            try { target.set(tem, cast(value, target.getType())); }
            catch (IllegalAccessException e) {
                throw new IOException("Failed to parse data into " + target.getName(), e);
            }
        }

        @Override
        public byte[] serialize(Template tem)
        throws IOException{

            // Again, this func expects the template object to have only 1 public field.

            byte[] data = null;
            Field target = null;

            for (Field field : tem.getClass().getDeclaredFields()) {

                if (Modifier.isPublic(field.getModifiers())) {

                    if (target != null)
                        throw new IOException("Multiple public fields found in " + tem.getClass().getName());

                    target = field;
                }
            }

            if (target == null)
                throw new IOException(
                    "Expected '" + tem.getClass().getName() + "' to have exactly 1 public field"
                );

            target.setAccessible(true);

            try {
                Object value = target.get(tem);
                data = value.toString().getBytes(StandardCharsets.UTF_8);
            } catch (IllegalAccessException e) {
                throw new IOException("Failed to serialize " + target.getName(), e);
            } catch (NullPointerException e) {
                throw new IOException("Template field '" + target.getName() + "' cannot be null", e);
            }
            
            return data;
        }
    }

    /**
     * Binc is short for Bin - Collection. It includes parsing of binary data into a collection of
     * values and serializing of the collection back into binary data.
     */
    public static class Binc<Template> implements TypeSerpar<Template>{

        @Override
        public void parse(byte[] data, Template tem)
        throws IOException{
            
            // This function expects the template to have exactly one public field of sequence.
            // Sequence can mean (only these), Iterables, premitive Arrays, Object Arrays.

            Field target = null;

            for (Field field : tem.getClass().getDeclaredFields()){

                if (!Modifier.isPublic(field.getModifiers())) continue;

                if (target != null)
                    throw new IOException("Multiple public fields found in " + tem.getClass().getName());

                if (field.getType().isArray() || Iterable.class.isAssignableFrom(field.getType()))
                    target = field;
            }

            if (target == null)
                throw new IOException(
                    "Expected '" + tem.getClass().getName() + "' to have exactly 1 public field"
                );

            String content = new String(data, StandardCharsets.UTF_8);
            String records[] = content.isEmpty() ? new String[0] : content.split("\n");

            Class<?> ftype = target.getType();

            try{

                if (ftype.isArray()){
                    Class<?> comptype = ftype.getComponentType();
                    Object arr = Array.newInstance(comptype, records.length);

                    for (int i = 0; i < records.length; i++) 
                        Array.set(arr, i, cast(records[i], comptype));

                    target.set(tem, arr);
                } else if (Iterable.class.isAssignableFrom(ftype)) {
                    Type genericType = target.getGenericType();

                    if (!(genericType instanceof ParameterizedType))
                        throw new IOException(
                            "Invalid public field in " + tem.getClass().getName() + ": " + target.getName()
                        );

                    Type elementType = ((ParameterizedType) genericType).getActualTypeArguments()[0];

                    if (!(elementType instanceof Class<?>))
                        throw new IOException(
                            "Invalid public field in " + tem.getClass().getName() + ": " + target.getName()
                        );

                    Class<?> componentType = (Class<?>) elementType;
                    Collection<Object> collection;

                    if (ftype.isAssignableFrom(ArrayList.class)) 
                        collection = new ArrayList<>();
                        
                    else if (ftype.isAssignableFrom(LinkedHashSet.class))
                        collection = new LinkedHashSet<>();
                        
                    else {
                        throw new IOException(
                            "Unsupported public field in " + tem.getClass().getName() + ": " + target.getName()
                        );
                    }

                    for (String record : records) collection.add(cast(record, componentType));

                    target.set(tem, collection);
                } else
                    throw new IOException(
                        "Invalid public field in " + tem.getClass().getName() + ": " + target.getName()
                    );
                
            } catch (IllegalAccessException e) {
                throw new IOException(
                    "Failed to parse data into " + tem.getClass().getName(), e
                );
            }
        }

        @Override
        public byte[] serialize(Template tem)
        throws IOException{

            // Expects the template object to have exactly one public field of sequence type.

            byte[] data = null;
            Field target = null;

            for (Field field : tem.getClass().getDeclaredFields()){

                if (!Modifier.isPublic(field.getModifiers())) continue;

                if (target != null)
                    throw new IOException("Multiple public fields found in " + tem.getClass().getName());

                if (field.getType().isArray() || Iterable.class.isAssignableFrom(field.getType()))
                    target = field;
            }

            if (target == null)
                throw new IOException(
                    "Expected '" + tem.getClass().getName() + "' to have exactly 1 public field"
                );

            target.setAccessible(true);

            try{
                Object value = target.get(tem);

                if (value == null)
                    throw new IOException("Template field '" + target.getName() + "' cannot be null");

                StringBuilder content = new StringBuilder();

                if (value.getClass().isArray()) {
                    int length = Array.getLength(value);

                    for (int i = 0; i < length; i++) {
                        Object element = Array.get(value, i);
                        content.append(element.toString()).append("\n");
                    }
                } else if (Iterable.class.isAssignableFrom(value.getClass())) {

                    for (Object element : (Iterable<?>) value) 
                        content.append(element.toString()).append("\n");
                } else
                    throw new IOException("Invalid public field in " + tem.getClass().getName());

                data = content.toString().getBytes(StandardCharsets.UTF_8);
            } catch (IllegalAccessException e) {
                throw new IOException("Failed to serialize " + tem.getClass().getName(), e);
            }
            
            return data;
        }
    }
}
