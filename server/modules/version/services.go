package version

import (
	"fmt"
	"mdcs-server/data"
	"mdcs-server/tools/version"
)

func updates(upd_data UpdateChkReq) (UpdateChkResp, error, int) {
	var resp UpdateChkResp

	app, err, status := appChk(upd_data)
	if err != nil {
		return UpdateChkResp{}, fmt.Errorf("Failed to check for updates: %w", err), status
	}

	plugins, err, status := pluginChk(upd_data)
	if err != nil {
		return UpdateChkResp{}, fmt.Errorf("Failed to check for plugin updates: %w", err), status
	}

	resp.App = app
	resp.Plugins = plugins
	resp.Changes = data.GetMetadata().Changes

	return resp, nil, 200
}

/*
If client has lower app version then suggested, server APIs may be broken or may
lead to other bugs.
Application will be blocked (handled by frontend) in such case
*/
func appChk(upd_data UpdateChkReq) (AppData, error, int) {
	metadata := data.GetMetadata()

	curr_app_ver, err := version.Parse(upd_data.App["current"])
	if err != nil {
		return AppData{}, fmt.Errorf("Invalid app version: %w", err), 400
	}

	min_sup_ver, err := version.Parse(metadata.App.MinSupported)
	if err != nil {
		return AppData{}, fmt.Errorf("Unable to verify min version for app"), 500
	}

	var app_data AppData
	app_data.Current = upd_data.App["current"]
	app_data.Available = metadata.App.Latest
	app_data.CriticalUpd = curr_app_ver.Major < min_sup_ver.Major
	app_data.Update = version.Lower(curr_app_ver, min_sup_ver)

	return app_data, nil, 200
}

/*
Incompatible plugin is when current version of a plugin is not supported by the
application.
If so, that plugin may not work as expected
*/
func pluginChk(upd_data UpdateChkReq) (map[string]PluginData, error, int) {
	metadata := data.GetMetadata()
	plugins := make(map[string]PluginData)

	curr_app_semver, err := version.Parse(upd_data.App["current"])
	if err != nil {
		return nil, fmt.Errorf("Invalid app version: %w", err), 400
	}

	for plgname, installed_ver := range upd_data.Plugins {
		var plugin_res PluginData

		plugin_meta, exists := metadata.Plugins[plgname]

		if !exists {
			continue
		}

		installed_semver, err := version.Parse(installed_ver)
		if err != nil {
			return nil, fmt.Errorf("Invalid plugin '%s' version: %w", plgname, err), 400
		}

		available_semver, err := version.Parse(plugin_meta.Available)
		if err != nil {
			return nil, fmt.Errorf("Unable to verify latest plugin '%s' version", plgname), 500
		}

		min_compat_semver, err := version.Parse(plugin_meta.CompatibleApps.Min)
		if err != nil {
			return nil, fmt.Errorf("Unable to verify min version for plugin '%s'", plgname), 500
		}

		max_compat_semver, err := version.Parse(plugin_meta.CompatibleApps.Max)
		if err != nil {
			return nil, fmt.Errorf("Unable to verify max version for plugin '%s'", plgname), 500
		}

		plugin_res.Current = installed_ver
		plugin_res.Available = plugin_meta.Available
		plugin_res.Update = version.Lower(installed_semver, available_semver)
		plugin_res.Compatible = version.Inrange(curr_app_semver, min_compat_semver, max_compat_semver)

		plugins[plgname] = plugin_res
	}

	return plugins, nil, 200
}
