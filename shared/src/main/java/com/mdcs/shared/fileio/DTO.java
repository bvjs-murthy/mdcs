package com.mdcs.shared.fileio;

import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.mdcs.shared.utils.SysUtils;

public class DTO{

    // Generic field rules class
    public static class FieldRules{
        public String name;
        public String type;

        public FieldRules(String name, String type){
            this.name = name;
            this.type = type;
        }
    }

    public interface Template{
        String getPath();
        String getFormat();
    }

    public static class Account implements Template{   

        private static final String path = Paths.get(
            SysUtils.getDataDir(), "entity", "account.conf"
        ).toString();

        public String
            user_id,
            username,
            email,
            auth_token,
            refresh_token;

        public boolean logged_in;

        public String getPath(){ return path; }
        public String getFormat(){ return "TEXT"; }

        public Account(String details[]){
            this.user_id = details[0];
            this.username = details[1];
            this.email = details[2];
            this.auth_token = details[3];
            this.refresh_token = details[4];
            this.logged_in = details[5].equals("true");
        }

        public Account(){}
    }

    public static class Device implements Template{

        private static final String path = Paths.get(
            SysUtils.getDataDir(), "entity", "device.conf"
        ).toString();

        public String
            device_id,
            device_name,
            workspace_id,
            workspace_name;

        public String getPath(){ return path; }
        public String getFormat(){ return "TEXT"; }

        public Device(String details[]){
            this.device_id = details[0];
            this.device_name = details[1];
            this.workspace_id = details[2];
            this.workspace_name = details[3];
        }

        public Device(){}
    }

    public static class Config implements Template{

        private static final String path = Paths.get(
            SysUtils.getDataDir(), "app", "config.json"
        ).toString();

        @JsonIgnore
        public String getPath(){ return path; }
        public String getFormat(){ return "JSON"; }

        // Just a place holder, this will be update during UI modules
        public String temp_field;
    }

    public static class Modules implements Template{

        private static final String path = Paths.get(
            SysUtils.getDataDir(), "app", "module.conf"
        ).toString();

        public String
            clipboard,
            fileshare,
            foldersync,
            protocols,
            app_access,
            schedule,
            host,
            client,
            mesh;

        @JsonIgnore
        public String getPath(){ return path; }
        public String getFormat(){ return "TEXT"; }

        public Modules(String details[]){
            this.clipboard = details[0];
            this.fileshare = details[1];
            this.foldersync = details[2];
            this.protocols = details[3];
            this.app_access = details[4];
            this.schedule = details[5];
            this.host = details[6];
            this.client = details[7];
            this.mesh = details[8];
        }

        public Modules(){}
    }

    public static class Data implements Template{

        private static final String path = Paths.get(
            SysUtils.getDataDir(), "app", "data.conf"
        ).toString();

        public String getPath(){ return path; }
        public String getFormat(){ return "TEXT"; }

        // Just a place holder, this will be update during later modules/services/plugins
        public String temp_field;
    }

    // Template for plugin internal strucutre
    public static class Plugin{
        public String path;
        public String avai_ver;
        public boolean compatible;
    }

    public static class Plugins implements Template{

        private static final String path = Paths.get(
            SysUtils.getDataDir(), "plugin", "installed.json"
        ).toString();

        @JsonIgnore
        public String getPath(){ return path; }
        public String getFormat(){ return "JSON"; }

        // plugin name -> Plugin
        public Map<String, Plugin> plugins = new HashMap<>();
    }

    public static class Cikey implements Template{

        private static final String path = Paths.get(
            SysUtils.getDataDir(), "secret", "cikey"
        ).toString();
        
        public String getPath(){ return path; }
        public String getFormat(){ return "TEXT"; }

        public static String getCiPath(){ return path; }
    }
}