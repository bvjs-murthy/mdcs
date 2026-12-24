package com.mdcs.core.bootstrap;

import java.io.IOException;
import java.util.List;
import com.mdcs.core.Stream;
import com.mdcs.shared.file.DTO;
import com.mdcs.shared.file.IO;
import com.mdcs.shared.models.Report;
import com.mdcs.shared.models.Report.AppState;

/**
 * Wrapper for template classes implementing DTO.Template.
 */

class TemplateRef<T extends DTO.Template<T>>{

    /**
     * Within this class, generic type of template is preserved as T. For the outside
     * implementations, it can be a wildcard.
     */

    private Class<T> template;
    private T temobj;

    protected void create()
    throws ReflectiveOperationException{
        this.temobj = this.template.getDeclaredConstructor().newInstance();
    }

    protected T get(){ return this.temobj; }

    protected void read()
    throws IOException{ IO.Template.read(this.temobj); }

    protected void write()
    throws IOException{ IO.Template.write(this.temobj); }

    protected String name(){ return this.template.getName(); }

    protected TemplateRef(Class<T> template){ this.template = template; }
}

public class Schema implements Runnable{
    private Stream stream;
    private Report report;

    /**
     * Template classes implementing DTO.Template<>. Note that this list can grow as more template
     * files are implemented.
     */

    private List<TemplateRef<?>> templates = List.of(
        new TemplateRef<>(DTO.Account.class),
        new TemplateRef<>(DTO.Device.class),
        new TemplateRef<>(DTO.Config.class),
        new TemplateRef<>(DTO.Modules.class),
        new TemplateRef<>(DTO.Data.class),
        new TemplateRef<>(DTO.Plugins.class),
        new TemplateRef<>(DTO.Cikey.class)
    );

    private void validate(){
        /**
         * The file is valid or not is checked automatically when we try to read it. Because, the
         * template file is read and is parsed to a template object directly by the Serpar.
         * 
         * So the file validation check need not be implemented here. If the file read operation
         * raises FileNotFoundException, then we create a default file assuming it is a fresh run.
         * Or if it just raises a broad IOException, it can be treated as file parsing exception
         * (assumption is made based on the Serpar implementation).
         * 
         * In case of IOException, don't touch the file (atleast for now) but just keep defaulted
         * data in memory, later when we implement recovery method, we will decide whether to
         * default the file or extract maximum possible data from it.
         */

        for (TemplateRef<?> ref : this.templates){

            try { ref.create(); }
            catch (ReflectiveOperationException e){
                this.stream.log(
                    this,
                    "CRITICAL",
                    "Failed to create template object for " + ref.name() + ": " + e
                );

                this.report.setAppState(AppState.TERMINATE);
                break;
            }

            try { ref.read(); }
            catch (java.io.FileNotFoundException e){
                this.stream.log(this, "WARNING", e.getLocalizedMessage());

                try { ref.write(); }
                catch (java.io.IOException e2){
                    this.stream.log(
                        this,
                        "CRITICAL",
                        "Failed to create default template file for " + ref.name() + ": " + e2.toString()
                    );

                    this.report.setAppState(AppState.TERMINATE);
                    break;
                }
            } catch (java.io.IOException e){
                this.stream.log(
                    this,
                    "ERROR",
                    "Failed to read template file for " + ref.name() + ": " + e.toString()
                );

                this.report.setAppState(AppState.TERMINATE);
                break;
            }
        }
    }
    
    @Override
    public void run(){
        this.stream.log(this, "INFO", "Initiated file system validation.");
        
        // Makes sure directories exist already
        IO.Utils.makedirs();
        
        this.validate();
    }

    protected Schema(Stream stream, Report report){
        this.stream = stream;
        this.report = report;
    }
}
