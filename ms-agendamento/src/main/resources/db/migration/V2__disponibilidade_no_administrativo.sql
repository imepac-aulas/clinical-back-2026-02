-- V2: os horários de atendimento dos médicos passam a vir do ms-administrativo (GET /disponibilidades/agenda),
-- que é o dono desse cadastro. A tabela local deixa de existir (o índice dela cai junto).
-- O item passa a guardar a sala da disponibilidade em que o horário foi encaixado.

DROP TABLE disponibilidade;

ALTER TABLE item_agendamento ADD COLUMN sala_id BIGINT;
