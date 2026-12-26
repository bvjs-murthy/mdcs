package shared

type Response struct {
	Status  bool              `json:"status"`
	Body    map[string]string `json:"body"`
	Message string            `json:"message"`
}
