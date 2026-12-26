package models

import "time"

// version_metadata DTO

type Range struct {
	Min string `json:"min"`
	Max string `json:"max"`
}

type Plugin struct {
	Available      string `json:"available"`
	MinSupported   string `json:"min_supported"`
	ReleaseD       string `json:"release_d"`
	CompatibleApps Range  `json:"compatible_apps"`
}

type App struct {
	Latest       string `json:"latest"`
	MinSupported string `json:"min_supported"`
	ReleaseD     string `json:"release_d"`
}

// Main DTO
type VerData struct {
	App     App               `json:"app"`
	Plugins map[string]Plugin `json:"plugins"`
	Changes []string          `json:"changes"`
	Fetched time.Time
}
