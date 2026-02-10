Docker must be installed in order to run tests

POST /api/v1/films	Create (multipart)	WF1 – stores the film, validates ≤ 1 GB, enriches data from DigiKat (NFR2) and computes ranking (WF3).

PUT /api/v1/films/{id}	Update	WF2 – any mutable field can be changed; ranking recomputed automatically.

GET /api/v1/films/{id}	Read single	Simple read‑only view.

GET /api/v1/films	List	WF4 – paging & sorting by any column (ranking, sizeBytes, …).

GET /api/v1/films/{id}/download	Download	WF5 – returns raw binary file (max 1 GB).

GET /api/v1/films/ranking?title=…	Ranking only (optional)	Shortcut to expose just the computed ranking.