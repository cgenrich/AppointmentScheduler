CREATE TABLE IF NOT EXISTS roles (
	id SERIAL PRIMARY KEY,
	name varchar(50) DEFAULT NULL
);

CREATE TABLE IF NOT EXISTS users (
	id SERIAL PRIMARY KEY,
	username varchar(50) NOT NULL,
	password char(80) NOT NULL,
	first_name varchar(50),
	last_name varchar(50),
	email varchar(50),
	mobile varchar(50),
	street varchar(50),
	city varchar(50),
	postcode varchar(50)
);


CREATE TABLE IF NOT EXISTS users_roles (
	user_id int NOT NULL,
	role_id int NOT NULL,
	PRIMARY KEY (user_id,role_id),

	CONSTRAINT FK_users_user FOREIGN KEY (user_id)
	REFERENCES users (id),

	CONSTRAINT FK_roles_role FOREIGN KEY (role_id)
	REFERENCES roles (id)
);


CREATE TABLE IF NOT EXISTS works (
  id SERIAL PRIMARY KEY,
  name VARCHAR(256),
  duration INT,
  price DECIMAL(10, 2),
	editable BOOLEAN,
	target VARCHAR(256),
  description TEXT
);

CREATE TABLE IF NOT EXISTS invoices (
	id SERIAL PRIMARY KEY,
	number VARCHAR(256),
	status VARCHAR(256),
	total_amount DECIMAL(10, 2),
	issued TIMESTAMP
);


CREATE TABLE IF NOT EXISTS appointments (
  id SERIAL PRIMARY KEY,
  "start" TIMESTAMP,
  "end" TIMESTAMP,
	canceled_at TIMESTAMP,
	status VARCHAR(20),
	id_canceler INT,
  id_provider INT,
  id_customer INT,
  id_work INT,
	id_invoice INT,
	CONSTRAINT appointments_users_canceler FOREIGN KEY (id_canceler) REFERENCES users (id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT appointments_users_customer FOREIGN KEY (id_customer) REFERENCES users (id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT appointments_works FOREIGN KEY (id_work) REFERENCES works (id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT appointments_users_provider FOREIGN KEY (id_provider) REFERENCES users (id) ON DELETE CASCADE ON UPDATE CASCADE,
	CONSTRAINT appointments_invoices FOREIGN KEY (id_invoice) REFERENCES invoices (id) ON DELETE CASCADE ON UPDATE CASCADE
);



CREATE TABLE IF NOT EXISTS works_providers (
  id_user INT NOT NULL,
  id_work INT NOT NULL,
  PRIMARY KEY (id_user, id_work),
  CONSTRAINT works_providers_users_provider FOREIGN KEY (id_user) REFERENCES users (id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT works_providers_works FOREIGN KEY (id_work) REFERENCES works (id) ON DELETE CASCADE ON UPDATE CASCADE
);

CREATE TABLE IF NOT EXISTS working_plans (
	id_provider int NOT NULL,
  monday TEXT,
	tuesday TEXT,
	wednesday TEXT,
	thursday TEXT,
	friday TEXT,
	saturday TEXT,
	sunday TEXT,
  PRIMARY KEY (id_provider),
	CONSTRAINT FK_appointments_provider FOREIGN KEY (id_provider) REFERENCES users (id)
);


CREATE TABLE IF NOT EXISTS messages (
	id SERIAL PRIMARY KEY,
	created_at TIMESTAMP,
	message TEXT,
	id_author INT,
  id_appointment INT,

	CONSTRAINT FK_notes_author FOREIGN KEY (id_author) REFERENCES users (id),
	CONSTRAINT FK_notes_appointment FOREIGN KEY (id_appointment) REFERENCES appointments (id)
);



CREATE TABLE IF NOT EXISTS corporate_customers (
	id_customer int NOT NULL,
	vat_number VARCHAR(256),
	company_name VARCHAR(256),
  PRIMARY KEY (id_customer),
	CONSTRAINT FK_corporate_customer_user FOREIGN KEY (id_customer) REFERENCES users (id)
);

CREATE TABLE IF NOT EXISTS providers (
	id_provider int NOT NULL,
  PRIMARY KEY (id_provider),
	CONSTRAINT FK_provider_user FOREIGN KEY (id_provider) REFERENCES users (id)
);


CREATE TABLE IF NOT EXISTS  retail_customers (
	id_customer int NOT NULL,
  PRIMARY KEY (id_customer),
	CONSTRAINT FK_retail_customer_user FOREIGN KEY (id_customer) REFERENCES users (id)
);

CREATE TABLE IF NOT EXISTS customers (
	id_customer int NOT NULL,
  PRIMARY KEY (id_customer),
	CONSTRAINT FK_customer_user FOREIGN KEY (id_customer) REFERENCES users (id)
);

CREATE TABLE IF NOT EXISTS notifications (
	id SERIAL PRIMARY KEY,
	title VARCHAR(256),
	message TEXT,
  created_at TIMESTAMP,
  url VARCHAR(256),
	is_read BOOLEAN,
  id_user INT,
	CONSTRAINT FK_notification_user FOREIGN KEY (id_user) REFERENCES users (id)
);


CREATE TABLE IF NOT EXISTS exchanges (
	id SERIAL PRIMARY KEY,
	exchange_status VARCHAR(256),
  id_appointment_requestor INT,
  id_appointment_requested INT,
	CONSTRAINT FK_exchange_appointment_requestor FOREIGN KEY (id_appointment_requestor) REFERENCES appointments (id),
  CONSTRAINT FK_exchange_appointment_requested FOREIGN KEY (id_appointment_requested) REFERENCES appointments (id)
);

-- INSERT available roles
INSERT INTO roles (id,name) VALUES
  (1,'ROLE_ADMIN'),
  (2,'ROLE_PROVIDER'),
  (3,'ROLE_CUSTOMER'),
  (4,'ROLE_CUSTOMER_CORPORATE'),
  (5,'ROLE_CUSTOMER_RETAIL');

-- INSERT admin account with username: 'admin' and password 'qwerty123'
INSERT INTO users (id, username, password)
VALUES (1, 'admin', '$2a$10$EqKcp1WFKVQISheBxkQJoOqFbsWDzGJXRz/tjkGq85IZKJJ1IipYi');
INSERT INTO users_roles (user_id, role_id)
VALUES (1, 1);

-- INSERT provider account with username: 'provider' and password 'qwerty123'
INSERT INTO users (id, username, password)
VALUES (2, 'provider', '$2a$10$EqKcp1WFKVQISheBxkQJoOqFbsWDzGJXRz/tjkGq85IZKJJ1IipYi');
INSERT INTO providers (id_provider)
VALUES (2);
INSERT INTO users_roles (user_id, role_id)
VALUES (2, 2);


-- INSERT retail customer account with username: 'customer_r' and password 'qwerty123'
INSERT INTO users (id, username, password)
VALUES (3, 'customer_r', '$2a$10$EqKcp1WFKVQISheBxkQJoOqFbsWDzGJXRz/tjkGq85IZKJJ1IipYi');
INSERT INTO customers (id_customer)
VALUES (3);
INSERT INTO retail_customers (id_customer)
VALUES (3);
INSERT INTO users_roles (user_id, role_id)
VALUES (3, 3);
INSERT INTO users_roles (user_id, role_id)
VALUES (3, 5);

-- INSERT corporate customer account with username: 'customer_c' and password 'qwerty123'
INSERT INTO users (id, username, password)
VALUES (4, 'customer_c', '$2a$10$EqKcp1WFKVQISheBxkQJoOqFbsWDzGJXRz/tjkGq85IZKJJ1IipYi');
INSERT INTO customers (id_customer)
VALUES (4);
INSERT INTO corporate_customers (id_customer, vat_number, company_name)
VALUES (4, '123456789', 'Company name');
INSERT INTO users_roles (user_id, role_id)
VALUES (4, 3);
INSERT INTO users_roles (user_id, role_id)
VALUES (4, 4);

INSERT INTO works (id, name, duration, price, editable, target, description)
VALUES (1, 'English lesson', 60, 100.00, true, 'retail',
        'This is english lesson with duration 60 minutes and price 100 pln');

INSERT INTO works_providers
VALUES (2, 1);
INSERT INTO working_plans
VALUES (2,
        '{"workingHours":{"start":[6,0],"end":[18,0]},"breaks":[],"timePeroidsWithBreaksExcluded":[{"start":[6,0],"end":[18,0]}]}',
        '{"workingHours":{"start":[6,0],"end":[18,0]},"breaks":[],"timePeroidsWithBreaksExcluded":[{"start":[6,0],"end":[18,0]}]}',
        '{"workingHours":{"start":[6,0],"end":[18,0]},"breaks":[],"timePeroidsWithBreaksExcluded":[{"start":[6,0],"end":[18,0]}]}',
        '{"workingHours":{"start":[6,0],"end":[18,0]},"breaks":[],"timePeroidsWithBreaksExcluded":[{"start":[6,0],"end":[18,0]}]}',
        '{"workingHours":{"start":[6,0],"end":[18,0]},"breaks":[],"timePeroidsWithBreaksExcluded":[{"start":[6,0],"end":[18,0]}]}',
        '{"workingHours":{"start":[6,0],"end":[18,0]},"breaks":[],"timePeroidsWithBreaksExcluded":[{"start":[6,0],"end":[18,0]}]}',
        '{"workingHours":{"start":[6,0],"end":[18,0]},"breaks":[],"timePeroidsWithBreaksExcluded":[{"start":[6,0],"end":[18,0]}]}');

ALTER SEQUENCE roles_id_seq RESTART WITH 6;
ALTER SEQUENCE users_id_seq RESTART WITH 5;
ALTER SEQUENCE works_id_seq RESTART WITH 2;