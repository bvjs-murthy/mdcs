package shared

import (
	"encoding/json"
	"net/http"
)

/*
Acts like global error handler for response writes. It is used the best when errors
are classified into extention classes of app error (parent write error).

Right now, it is just a util function that saves us from writing this common
multiple times.
*/
func ProcessErr(respld Response, res http.ResponseWriter, status int) {
	respld.Status = false
	respld.Body = nil

	payload, err := json.Marshal(respld)

	if err != nil {
		http.Error(res, "Internal server error", http.StatusInternalServerError)
		return
	}

	res.Header().Set("Content-Type", "application/json")
	res.WriteHeader(status)
	res.Write(payload)
}
