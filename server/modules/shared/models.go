package shared

type Response struct {
	Status  bool   `json:"status"`
	Body    string `json:"body"`
	Message string `json:"message"`
}
