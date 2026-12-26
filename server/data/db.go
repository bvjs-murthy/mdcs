package data

import (
	"context"
	"fmt"
	"os"

	"github.com/jackc/pgx/v5/pgxpool"
)

var Pool *pgxpool.Pool

func Connect() (*pgxpool.Pool, error) {
	var err error

	url := os.Getenv("DB_CONN_STR")
	Pool, err = pgxpool.New(context.Background(), url)

	if err != nil {
		return nil, fmt.Errorf("CRITICAL: Failed to create database connection: %w", err)
	}

	if err := Pool.Ping(context.Background()); err != nil {
		Pool.Close()
		Pool = nil

		return nil, fmt.Errorf("CRITICAL: Failed to persist database connection: %w", err)
	}

	return Pool, nil
}
