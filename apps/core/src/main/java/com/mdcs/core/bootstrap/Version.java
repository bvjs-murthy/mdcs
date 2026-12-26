package com.mdcs.core.bootstrap;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import com.mdcs.shared.file.DTO;
import com.mdcs.shared.file.IO;
import com.mdcs.shared.models.Report;
import com.mdcs.shared.models.Report.AppState;
import com.mdcs.shared.models.bootstrap.Network;
import com.mdcs.shared.models.bootstrap.Network.UpdReq;
import com.mdcs.shared.models.bootstrap.Network.UpdRes;
import com.mdcs.shared.network.ProtoMet;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.mdcs.core.Stream;
import com.mdcs.core.Stream.Message;
import com.mdcs.core.Stream.UpdateAct;

/**
 * Validates version format, checks for update and plugin compatibilty between plugins and
 * application version.
 */

/**
 * For now only plugin to application compatibility is checked. Assuming if a plugin is compatible
 * with the application, they are compatible with another plugin which is compatible with the 
 * application aswell.
 */

public class Version implements Runnable{
    private Stream stream;
    private Report report;
    private ProtoMet server;
    private Properties ver;
    private Network.UpdRes ver_meta;
    private DTO.Plugins plugins;
    
    private void pluginUpate(){
        /**
         * Plugin update availabiity can be of 2 types.
         * One is when new version is available but the current version is still supported by the
         * application.
         * Another is when current version has become incompatible with the application. In such
         * cases, respective plugin is marked incompatible and its existence is neglected.
         */

        Map<String, UpdRes.Plugin> plugins = this.ver_meta.body.plugins;

        for (String name : plugins.keySet()){
            UpdRes.Plugin plugin = plugins.get(name);
            String curr_ver = plugin.current;
            String avail_ver = plugin.available;

            this.plugins.plugins.get(name).compatible = plugin.compatible;

            if (plugin.update){
                this.stream.log(
                    this, "INFO", 
                    "Plugin update available " +
                        "[name=" + name + " current=" + curr_ver + " available=" + avail_ver + "]"
                );

                this.stream.send(
                    new Message(
                        UpdateAct.PLUGIN,
                        null,
                        name + " " + curr_ver + " " + avail_ver
                    )
                );
            }
        }
        
        try{ IO.Template.write(this.plugins); }
        catch (Exception e){
            /**
             * When can't write the plugin compatibility back to file, can't say if that plugin is
             * valid or not further in application. So, treating all the plugins incompatible.
             */
            
            throw new RuntimeException("Failed to persist plugin compatibility.");
        }
    }
    
    private void appUpdate(){
        /**
         * From the metadata we get from the server, will decide if app update is available or not.
         *
         * An app update is classified into:
         *   - Critical update
         *   - Minor update
         *   - Patch update
         *
         * In case of critical update, will block the main app execution (May include modular block
         * in future updates).
         * In any other cases, will continue to app after noticing the user about the update.
         */

        String curr_ver = this.ver_meta.body.app.current;
        String avail_ver = this.ver_meta.body.app.available;
    
        // Checking for critical update
        if (this.ver_meta.body.app.critical_upd){
            // Block the app startup and inform user

            this.stream.log(
                this, "CRITICAL",
                "Critical update required [current=" + curr_ver + " available=" + avail_ver + "]"
                    + "; Application blocked."
            );

            this.stream.send(
                new Message(UpdateAct.CRITICAL, null, curr_ver + " " + avail_ver)
            );
            this.report.setAppState(AppState.BLOCK);

            return;
        }
    
        if (this.ver_meta.body.app.update){
            // New update available => Notify user and continue app execution

            this.stream.log(
                this, "INFO",
                "Optional update available [current=" + curr_ver + " available=" + avail_ver + "]"
            );

            this.stream.send(
                new Message(
                    UpdateAct.OPTIONAL, 
                    null, 
                    curr_ver + " " + avail_ver
                )
            );
        }
    }

    private void metadata()
    throws RuntimeException{
        /*
        It may be noted that this metadata is only for version validation and update check during
        bootstrap. Later when user wants to update the applcation or plugins, they will use update
        manager which will require another kind of metadata. Thus, there is no need to persist
        this out of this class.
        */
        
        try { IO.Template.read(this.plugins); }
        catch (FileNotFoundException fe){
            // This case implies that bootstrap was failed or the user has deleted the file.
            // Then treat like there are no plugins installed and continue.

            this.stream.log(this, "ERROR", fe.getLocalizedMessage());
        } catch (IOException ie){
            // This can either be a file corruption or development issue. If it is file corruption
            // treat like there are no plugins installed.

            this.stream.log(this, "ERROR", "Failed to parse Plugins data.");
        }

        try{
            Map<String, DTO.Plugin> plg_data;

            if (this.plugins == null || (plg_data = this.plugins.plugins) == null)
                plg_data = new HashMap<>();

            // Final object to send to server
            UpdReq message = new UpdReq();
            message.body = new UpdReq.Body();
            
            message.body.app.current = this.ver.getProperty("app.version");

            for (String name : plg_data.keySet())
                message.body.plugins.put(
                    name,
                    plg_data.get(name).avai_ver
                );

            HttpResponse<String> res = server.post(message);
            
            try{
                this.ver_meta = IO.Utils.toObject(res.body(), Network.UpdRes.class);

                if (!this.ver_meta.status)
                    throw new RuntimeException(this.ver_meta.message);

                this.stream.log(this, "INFO", this.ver_meta.message);
            } catch (JsonProcessingException e){
                throw new RuntimeException(res.body());
            }
        } catch (IOException e){
            /**
             * This means, there were I/O errors while sending request or receiving response.
             * Whateverit is, we didn't get the metadata we want. So, we shouldn't continue with
             * app and plugin updates because we don't have required data.
             */

            throw new RuntimeException("Failed to fetch version metadata (server-I/O err).");
        } catch (InterruptedException e){
            /**
             * This implies that server request was interrupted while in process. So, will continue
             * to application without update check
             */

            Thread.currentThread().interrupt();
            throw new RuntimeException("Failed to fetch version metadata (server-Interruption err).");
        }
    }

    private boolean format() {
        /*
        A particular module's version is valid if it matches the RegEx below. If a particular
        version string is not valid, we abort the startup of the application (for now). In future
        versions, can suspend afected modules and continue to application.
        */

        for (String key : this.ver.stringPropertyNames()) {
            String version = this.ver.getProperty(key);

            if (!version.matches("^[0-9]+\\.[0-9]+\\.[0-9]$")) {
                // The version of this module is not in the valid form.
                
                this.stream.log(
                    this, "ERROR",
                    "Invalid version format for '" + key + "' {" + version + "}."
                );

                return false;
            }
        }

        return true;
    }

    @Override
    public void run(){
        this.stream.log(
            this, "INFO", 
            "Initiated installed version verification and update check."
        );

        if (!this.format()){
            this.report.setAppState(AppState.TERMINATE);
            return;
        }

        try{
            this.metadata();
            this.appUpdate();
            this.pluginUpate();
        } catch (RuntimeException e){
            this.stream.log(this, "ERROR", e.getLocalizedMessage());
        }
    }
    
    protected Version(Stream stream, ProtoMet server, Properties ver, Report report){
        this.stream = stream;
        this.server = server;
        this.ver = ver;
        this.report = report;
    }
}
