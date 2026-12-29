package version

import (
	"encoding/json"
	"io"
	"mdcs-server/modules/shared"
	"net/http"
)

// Still need to improve the error handling and write responses accordingly

/*
Version check is intentionally kept without authentication so that users can check for
updates or compatibilities
*/
func versionCheck(res http.ResponseWriter, req *http.Request) {
	data, err := io.ReadAll(req.Body)

	if err != nil {
		respld := shared.Response{
			Message: "Failed to read payload.",
		}

		shared.ProcessErr(respld, res, 500)
		return
	}

	var upd_data UpdateChkReq

	if err = json.Unmarshal(data, &upd_data); err != nil {
		respld := shared.Response{
			Message: "Failed to parse payload contents.",
		}

		shared.ProcessErr(respld, res, 400)
		return
	}

	resp, err, status := updates(upd_data)
	if err != nil {
		shared.ProcessErr(shared.Response{Message: err.Error()}, res, status)
		return
	}

	json_resp, err := json.Marshal(resp)
	if err != nil {
		respld := shared.Response{
			Message: "Failed to serialize application payload contents.",
		}

		shared.ProcessErr(respld, res, 500)
		return
	}

	respld := shared.Response{
		Status:  true,
		Body:    string(json_resp),
		Message: "Application and plugins version verification successful.",
	}

	json_data, err := json.Marshal(respld)
	if err != nil {
		respld := shared.Response{
			Message: "Failed to serialize payload contents.",
		}

		shared.ProcessErr(respld, res, 500)
		return
	}

	res.Header().Set("Content-Type", "application/json")
	res.Write(json_data)
}
