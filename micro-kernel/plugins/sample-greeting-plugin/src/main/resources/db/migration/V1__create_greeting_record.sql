create table greeting_record (
    id integer primary key,
    message varchar(200) not null
);

insert into greeting_record (id, message) values (1, 'Hello from the plugin schema');