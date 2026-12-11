-- Add justification to peer_grading table (same type as choice_interaction_response.explanation)
ALTER TABLE `peer_grading` ADD COLUMN `justification` TEXT NULL;

-- Rename the evaluation phase config ALL_AT_ONCE into LIKERT_WITHOUT_JUSTIFICATION
ALTER TABLE `sequence` ALTER COLUMN `evaluation_phase_config` SET DEFAULT 'LIKERT_WITHOUT_JUSTIFICATION';
UPDATE `sequence` SET `evaluation_phase_config` = 'LIKERT_WITHOUT_JUSTIFICATION' WHERE `evaluation_phase_config` = 'ALL_AT_ONCE';
