package version

// Incoming data DTO
type UpdateChkReq struct {
	App     map[string]string `json:"app"`
	Plugins map[string]string `json:"plugins"`
}

// Response DTO
type AppData struct {
	Current     string `json:"current"`
	Available   string `json:"available"`
	CriticalUpd bool   `json:"critical_upd"`
	Update      bool   `json:"update"`
}

type PluginData struct {
	Current    string `json:"current"`
	Available  string `json:"available"`
	Update     bool   `json:"update"`
	Compatible bool   `json:"compatible"`
}

type UpdateChkResp struct {
	App     AppData               `json:"app"`
	Plugins map[string]PluginData `json:"plugins"`
	Changes []string              `json:"changes"`
}
