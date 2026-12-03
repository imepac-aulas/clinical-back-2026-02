create table tb_unidade (id binary(16) not null primary key, nome varchar(255) not null, endereco varchar(255));
alter table tb_localestoque add column unidade_id binary(16);
alter table tb_localestoque add constraint fk_local_unidade foreign key (unidade_id) references tb_unidade(id);
