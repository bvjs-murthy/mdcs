package com.mdcs.core.bootstrap;

import java.io.IOException;
import java.net.http.HttpResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.mdcs.core.Stream;
import com.mdcs.shared.file.IO;
import com.mdcs.shared.file.DTO.Account;
import com.mdcs.shared.models.auth.Network.TokvalReq;
import com.mdcs.shared.models.auth.Network.TokvalRes;
import com.mdcs.shared.network.ProtoMet;
import com.mdcs.shared.security.TokCipher;

/**
 * Determines the user state: 
 *   - logged in
 *   - logged out & auth required
 *   - logged out & auth not required
 *
 * This is done based on status of Accounts.json file and the auth, refresh tokens availability or
 * correctness.
 *   - File exists & auth / refresh tokens are valid => logged in
 *   - File exists & auth & refresh tokens not valid => logged out
 *   - File doesn't exist => logged out
 *   - Manually logged out => logged out (implemented in future versions)
 */

public class UserState {
    // This phase of bootstrap is executed independent of other phases, not in parallel with them.

    private final Stream stream;
    private final ProtoMet server;

    private Account read(){
        /**
         * If came to this phase, format of account.json would have already validated before. So,
         * assuming it is correct and neglecting exceptions here.
         */

        try{
            Account acc = new Account(); IO.Template.read(acc);
            return acc;
        } catch (IOException e){
            return null;
        } catch (Exception e){ return null; }
    }

    private String state(){
        Account acc;
        
        if ((acc = this.read()) == null || !acc.logged_in) return "LOGGED_OUT";
        
        // If any of the below important fields are empty, that means, this is the first run of
        // the application on current device.
        if (
            (acc.userid == null || acc.userid.isEmpty())
            || (acc.username == null || acc.username.isEmpty())
            || (acc.email == null || acc.email.isEmpty())
            || (acc.authtok == null || acc.authtok.isEmpty())
            || (acc.refreshtok == null || acc.refreshtok.isEmpty())
        ) return "LOGGED_OUT";

        try{
            TokvalReq message = new TokvalReq();
            message.body = new TokvalReq.Body(
                TokCipher.decrypt(acc.authtok),
                TokCipher.decrypt(acc.refreshtok)
            );

            HttpResponse<String> res = this.server.post(message);

            try{
                TokvalRes tokval = IO.Utils.toObject(res.body(), TokvalRes.class);

                if (!tokval.status){
                    this.stream.log(this, "ERROR", tokval.message);
                    return "LOGGED_OUT";
                }

                this.stream.log(this, "INFO", tokval.message);

                acc.authtok = TokCipher.encrypt(tokval.body.authtok);
                acc.refreshtok = TokCipher.encrypt(tokval.body.refreshtok);

                try{ IO.Template.write(acc); }
                catch (IOException e){
                    this.stream.log(this, "CRITICAL", "Failed to persist access tokens.");
                    return "LOGGED_OUT";
                }
            } catch (JsonProcessingException e){
                this.stream.log(this, "ERROR", res.body());
                return "LOGGED_OUT";
            }
        } catch (IOException e){
            this.stream.log(this, "ERROR", "Failed to validate access tokens (server-I/O err).");
            return "LOGGED_OUT";
        } catch (InterruptedException e){
            this.stream.log(this, "ERROR", "Failed to validate access tokens (server-interrupted err).");
            return "LOGGED_OUT";
        }

        return "LOGGED_IN";
    }

    public String resolve(){
        String usr_state = this.state();
        this.stream.log(this, "INFO", "Resolved user state to " + usr_state + ".");
        
        return usr_state;
    }
    
    public UserState(ProtoMet server, Stream stream){
        this.server = server;
        this.stream = stream;
    }
}
