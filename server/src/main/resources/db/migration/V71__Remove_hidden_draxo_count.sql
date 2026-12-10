UPDATE choice_interaction_response response
LEFT JOIN (
    SELECT response_id,
           COUNT(*) AS evaluation_count,
           COUNT(CASE WHEN type = 'DRAXO' THEN 1 END) AS draxo_count,
           COUNT(CASE WHEN hidden_by_teacher = TRUE THEN 1 END) AS hidden_count
    FROM peer_grading
    WHERE removed_by_teacher = FALSE
    GROUP BY response_id
) evaluations ON evaluations.response_id = response.id
SET response.evaluation_count = COALESCE(evaluations.evaluation_count, 0),
    response.draxo_evaluation_count = COALESCE(evaluations.draxo_count, 0),
    response.evaluation_hidden_count = COALESCE(evaluations.hidden_count, 0);

ALTER TABLE choice_interaction_response DROP COLUMN draxo_evaluation_hidden_count;
