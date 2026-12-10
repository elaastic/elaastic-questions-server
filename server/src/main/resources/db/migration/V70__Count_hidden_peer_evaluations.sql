ALTER TABLE choice_interaction_response
    ADD COLUMN evaluation_hidden_count INT NOT NULL DEFAULT 0;

UPDATE choice_interaction_response response
LEFT JOIN (
    SELECT response_id,
           COUNT(*) AS hidden_count,
           COUNT(CASE WHEN type = 'DRAXO' THEN 1 END) AS hidden_draxo_count
    FROM peer_grading
    WHERE hidden_by_teacher = TRUE
    GROUP BY response_id
) hidden ON hidden.response_id = response.id
SET response.evaluation_hidden_count = COALESCE(hidden.hidden_count, 0),
    response.draxo_evaluation_hidden_count = COALESCE(hidden.hidden_draxo_count, 0);
