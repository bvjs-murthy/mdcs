package com.mdcs.shared.file;

import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.mdcs.shared.utils.SysUtils;

public class DTO{

    public interface Template<T extends Template<T>>{
        String getPath();
        Serpar.TypeSerpar<T> getSerpar();
    }

    public static class Account implements Template<Account>{   

        private static final String path = Paths.get(
            SysUtils.getDataDir(), "entity", "account.conf"
        ).toString();

        public String userid, username, email, authtok, refreshtok;
        public boolean logged_in;

        public String getPath(){ return path; }
        public Serpar.TypeSerpar<Account> getSerpar(){ return new Serpar.Conf<Account>(); }
    }

    public static class Device implements Template<Device>{

        private static final String path = Paths.get(
            SysUtils.getDataDir(), "entity", "device.conf"
        ).toString();

        public String device_id, device_name, workspace_id, workspace_name;

        public String getPath(){ return path; }
        public Serpar.TypeSerpar<Device> getSerpar(){ return new Serpar.Conf<Device>(); }
    }

    public static class Config implements Template<Config>{

        @JsonIgnore
        private static final String path = Paths.get(
            SysUtils.getDataDir(), "app", "config.json"
        ).toString();

        @JsonIgnore
        public String getPath(){ return path; }

        @JsonIgnore
        public Serpar.TypeSerpar<Config> getSerpar(){ return new Serpar.Json<Config>(); }

        // Just a place holder, this will be update during UI modules
        public String temp_field;
    }

    public static class Modules implements Template<Modules>{

        private static final String path = Paths.get(
            SysUtils.getDataDir(), "app", "module.conf"
        ).toString();

        public String clipboard, fileshare, foldersync, protocols, app_access, schedule, host;
        public String client, mesh;

        @JsonIgnore
        public String getPath(){ return path; }
        public Serpar.TypeSerpar<Modules> getSerpar(){ return new Serpar.Conf<Modules>(); }
    }

    public static class Data implements Template<Data>{

        private static final String path = Paths.get(
            SysUtils.getDataDir(), "app", "data.conf"
        ).toString();

        public String getPath(){ return path; }
        public Serpar.TypeSerpar<Data> getSerpar(){ return new Serpar.Conf<Data>(); }

        // Just a place holder, this will be update during later modules/services/plugins
        public String temp_field;
    }

    // Template for plugin internal strucutre
    public static class Plugin{
        public String path;
        public String avai_ver;
        public boolean compatible;
    }

    public static class Plugins implements Template<Plugins>{

        @JsonIgnore
        private static final String path = Paths.get(
            SysUtils.getDataDir(), "plugin", "installed.json"
        ).toString();

        @JsonIgnore
        public String getPath(){ return path; }

        @JsonIgnore
        public Serpar.TypeSerpar<Plugins> getSerpar(){ return new Serpar.Json<Plugins>(); }

        // plugin name -> Plugin
        public Map<String, Plugin> plugins = new HashMap<>();
    }

    public static class Cikey implements Template<Cikey>{

        private static final String path = Paths.get(
            SysUtils.getDataDir(), "secret", "cikey"
        ).toString();

        public String cikey;
        
        public String getPath(){ return path; }
        public Serpar.TypeSerpar<Cikey> getSerpar(){ return new Serpar.Bins<Cikey>(); } 

        public static String getCiPath(){ return path; }
    }
}
