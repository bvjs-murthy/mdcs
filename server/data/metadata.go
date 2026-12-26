package data

import (
	"context"
	"encoding/json"
	"fmt"
	"io"
	"mdcs-server/models"
	"net/http"
	"os"
	"sync"
	"time"
)

var (
	metadata      *models.VerData
	metadata_lock sync.RWMutex
)

// Returns current snapshot of version metadata
func GetMetadata() models.VerData {
	metadata_lock.RLock()
	defer metadata_lock.RUnlock()

	return *metadata
}

// Updates local metadata by fetching from external source.
func FetchMetadata() error {

	// Server startup must fail if metadata server is unreachable

	url := os.Getenv("VER_DATA_URL")

	if url == "" {
		return fmt.Errorf("CRITICAL: Failed to locate VER_DATA_URL field (in .env).")
	}

	client := http.Client{Timeout: 10 * time.Second}
	res, err := client.Get(url)

	if err != nil {
		return fmt.Errorf("CRITICAL: Failed to fetch version metadata: %w", err)
	}

	defer res.Body.Close()

	if res.StatusCode != http.StatusOK {
		return fmt.Errorf("CRITICAL: Failed to fetch version metadata: HTTP %s", res.Status)
	}

	data, err := io.ReadAll(res.Body)

	if err != nil {
		return fmt.Errorf("CRITICAL: Failed to read version metadata: %w", err)
	}

	var localmeta models.VerData
	err = json.Unmarshal(data, &localmeta)

	if err != nil {
		return fmt.Errorf("CRITICAL: Failed to parse version metadata: %w", err)
	}

	localmeta.Fetched = time.Now()

	metadata_lock.Lock()
	metadata = &localmeta
	metadata_lock.Unlock()

	return nil
}

// Sets ticker to fetch metadata at regular intervals
func RefreshMetadata(ctx context.Context) {

	go func() {
		// Constant: Waiting time before making another version metadata fetch
		META_REFRESH_INTERVAL := 50 * time.Minute

		tick := time.NewTicker(META_REFRESH_INTERVAL)
		defer tick.Stop()

		for {
			select {
			case <-tick.C:
				if err := FetchMetadata(); err != nil {
					fmt.Fprintln(os.Stderr, "ERROR: Failed to refresh version metadata: %w", err)
				}

			case <-ctx.Done():
				return
			}
		}
	}()
}
