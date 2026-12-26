package main

// Main Server for MDCS

import (
	"context"
	"fmt"
	"mdcs-server/core/bootstrap"
	"mdcs-server/data"
	"mdcs-server/modules"
	"net/http"
	"os"
)

func main() {

	if err := bootstrap.Run(); err != nil {
		fmt.Fprintln(os.Stderr, err)
		return
	}

	ctx, cancel := context.WithCancel(context.Background())
	defer cancel()

	data.RefreshMetadata(ctx)

	db, err := data.Connect()

	if err != nil {
		fmt.Fprintln(os.Stderr, err)
		return
	}

	defer db.Close()

	mux := http.NewServeMux()
	modules.Router(mux)
	app := http.StripPrefix("/mdcs", mux)

	port := os.Getenv("PORT")

	if port == "" {
		fmt.Fprintln(os.Stderr, "CRITICAL: Failed to locate PORT field (in .env).")
		return
	}

	fmt.Fprintln(os.Stderr, "INFO: Initiated server. Listening at :"+port+"...")

	if err := http.ListenAndServe("0.0.0.0:"+port, app); err != nil {
		fmt.Fprintln(os.Stderr, "CRITICAL: Failed to initiate server: %w", err)
	}
}
