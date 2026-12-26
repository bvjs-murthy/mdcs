package bootstrap

// Manages startup process of the application

import (
	"fmt"
	"mdcs-server/data"
	"os"
)

/*
Bootstrap includes the phases:
- Load .env file globally
- Fetch the latest verion metadata and cache it
- Check persistence files existence and validate their format and schema
*/

func Run() error {
	fmt.Fprintln(os.Stderr, "INFO: Initiated server bootstrap.")

	if err := env(); err != nil {
		return fmt.Errorf("CRITICAL: Failed to load .env file: %w", err)
	}

	if err := data.FetchMetadata(); err != nil {
		return err
	}

	return nil
}
