CREATE TABLE IF NOT EXISTS sys_user (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(50) NOT NULL UNIQUE,
  password VARCHAR(128) NOT NULL,
  salt VARCHAR(32) NOT NULL,
  real_name VARCHAR(50),
  role VARCHAR(20) NOT NULL DEFAULT 'STUDENT',
  college VARCHAR(100),
  student_no VARCHAR(40),
  phone VARCHAR(20),
  email VARCHAR(100),
  status TINYINT DEFAULT 1,
  fail_count INT DEFAULT 0,
  lock_until DATETIME,
  last_login DATETIME,
  create_time DATETIME,
  update_time DATETIME
);

CREATE TABLE IF NOT EXISTS competition (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(30) NOT NULL UNIQUE,
  name VARCHAR(150) NOT NULL,
  type VARCHAR(40),
  level VARCHAR(20),
  year VARCHAR(8),
  organizer VARCHAR(120),
  start_time DATETIME,
  end_time DATETIME,
  signup_start DATETIME,
  signup_end DATETIME,
  submit_deadline DATETIME,
  quota INT NOT NULL DEFAULT 0,
  registered_count INT NOT NULL DEFAULT 0,
  requirement TEXT,
  leave_note TEXT,
  description TEXT,
  status VARCHAR(20) NOT NULL DEFAULT '筹备中',
  create_by BIGINT,
  create_time DATETIME,
  update_time DATETIME
);

CREATE TABLE IF NOT EXISTS competition_track (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  competition_id BIGINT NOT NULL,
  name VARCHAR(80),
  group_name VARCHAR(80),
  quota INT DEFAULT 0,
  weight_template VARCHAR(255),
  status VARCHAR(10) DEFAULT '启用',
  create_time DATETIME
);

CREATE TABLE IF NOT EXISTS registration (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(30) NOT NULL UNIQUE,
  competition_id BIGINT NOT NULL,
  track_id BIGINT,
  user_id BIGINT NOT NULL,
  project_name VARCHAR(150) NOT NULL,
  team_name VARCHAR(120),
  track VARCHAR(80),
  group_name VARCHAR(80),
  college VARCHAR(100),
  leader_name VARCHAR(50),
  advisor VARCHAR(150),
  team_size INT DEFAULT 1,
  contact_phone VARCHAR(20),
  intro TEXT,
  stage VARCHAR(20) DEFAULT '创意构想',
  status VARCHAR(20) DEFAULT '待审查',
  final_score DECIMAL(6,2),
  award_level VARCHAR(20),
  rank_no INT,
  return_count INT DEFAULT 0,
  signup_time DATETIME,
  update_time DATETIME
);

CREATE TABLE IF NOT EXISTS team_member (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  registration_id BIGINT NOT NULL,
  name VARCHAR(50),
  student_no VARCHAR(40),
  role VARCHAR(30),
  duty VARCHAR(150),
  join_time DATETIME
);

CREATE TABLE IF NOT EXISTS material (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  registration_id BIGINT NOT NULL,
  competition_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  material_type VARCHAR(20) NOT NULL,
  file_name VARCHAR(200),
  original_name VARCHAR(255),
  file_path VARCHAR(500),
  file_size BIGINT,
  file_ext VARCHAR(12),
  version INT DEFAULT 1,
  status VARCHAR(20) DEFAULT '已提交',
  review_comment VARCHAR(300),
  upload_time DATETIME,
  update_time DATETIME,
  UNIQUE (registration_id, material_type)
);

CREATE TABLE IF NOT EXISTS form_review (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  review_no VARCHAR(30),
  registration_id BIGINT NOT NULL,
  competition_id BIGINT,
  reviewer_id BIGINT,
  conclusion VARCHAR(20),
  missing_count INT DEFAULT 0,
  invalid_count INT DEFAULT 0,
  return_count INT DEFAULT 0,
  dup_similarity DECIMAL(5,4),
  dup_target_name VARCHAR(150),
  dup_conclusion VARCHAR(30),
  rule_tips VARCHAR(500),
  opinion VARCHAR(500),
  review_time DATETIME
);

CREATE TABLE IF NOT EXISTS dup_check (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  registration_id BIGINT NOT NULL,
  competition_id BIGINT,
  project_code VARCHAR(30),
  project_name VARCHAR(150),
  target_registration_id BIGINT,
  target_code VARCHAR(30),
  target_name VARCHAR(150),
  jaccard DECIMAL(5,4),
  simhash DECIMAL(5,4),
  similarity DECIMAL(5,4),
  conclusion VARCHAR(30),
  scan_time DATETIME
);

CREATE TABLE IF NOT EXISTS expert (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(30),
  name VARCHAR(50),
  unit VARCHAR(120),
  title VARCHAR(50),
  field VARCHAR(200),
  sessions INT,
  phone VARCHAR(20),
  email VARCHAR(100),
  assign_count INT DEFAULT 0,
  status VARCHAR(20) DEFAULT '可用',
  create_time DATETIME
);

CREATE TABLE IF NOT EXISTS review_assign (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(30),
  registration_id BIGINT NOT NULL,
  competition_id BIGINT,
  expert_id BIGINT NOT NULL,
  status VARCHAR(20) DEFAULT '已指派',
  avoid_reason VARCHAR(255),
  match_score INT,
  assign_time DATETIME,
  accept_time DATETIME,
  submit_time DATETIME
);

CREATE TABLE IF NOT EXISTS review_score (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(30),
  assign_id BIGINT,
  registration_id BIGINT NOT NULL,
  competition_id BIGINT,
  expert_id BIGINT,
  innovation DECIMAL(5,2),
  commercial DECIMAL(5,2),
  team DECIMAL(5,2),
  social DECIMAL(5,2),
  presentation DECIMAL(5,2),
  total DECIMAL(6,2),
  comment VARCHAR(500),
  status VARCHAR(20) DEFAULT '已提交',
  score_time DATETIME
);

CREATE TABLE IF NOT EXISTS score_result (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  registration_id BIGINT NOT NULL UNIQUE,
  competition_id BIGINT,
  track VARCHAR(80),
  group_name VARCHAR(80),
  group_key VARCHAR(100),
  expert_count INT,
  min_score DECIMAL(6,2),
  max_score DECIMAL(6,2),
  diff DECIMAL(6,2),
  remove_extreme TINYINT DEFAULT 0,
  final_score DECIMAL(6,2),
  rank_no INT,
  group_total INT,
  award_level VARCHAR(20),
  consistency VARCHAR(20),
  calc_time DATETIME
);

CREATE TABLE IF NOT EXISTS score_appeal (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(30),
  registration_id BIGINT NOT NULL,
  applicant_id BIGINT,
  reason VARCHAR(500),
  status VARCHAR(20) DEFAULT '待处理',
  reply VARCHAR(500),
  apply_time DATETIME,
  handle_time DATETIME
);

CREATE TABLE IF NOT EXISTS achievement (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(30),
  registration_id BIGINT,
  name VARCHAR(150),
  type VARCHAR(40),
  obtain_date DATE,
  sign_unit VARCHAR(120),
  convertible TINYINT DEFAULT 0,
  status VARCHAR(20) DEFAULT '已登记',
  remark VARCHAR(300),
  create_time DATETIME
);

CREATE TABLE IF NOT EXISTS transform_track (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(30),
  achievement_id BIGINT,
  partner VARCHAR(150),
  mode VARCHAR(50),
  amount DECIMAL(10,2),
  stage VARCHAR(20) DEFAULT '未启动',
  follow_count INT DEFAULT 0,
  last_follow DATETIME,
  follower VARCHAR(80),
  create_time DATETIME
);

CREATE TABLE IF NOT EXISTS follow_record (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  track_id BIGINT,
  content VARCHAR(500),
  remark VARCHAR(300),
  follower VARCHAR(80),
  follow_time DATETIME
);

CREATE TABLE IF NOT EXISTS ai_chat_log (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT,
  username VARCHAR(50),
  chat_type VARCHAR(20),
  question TEXT,
  answer TEXT,
  create_time DATETIME
);

CREATE TABLE IF NOT EXISTS ai_knowledge (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  title VARCHAR(150),
  category VARCHAR(50),
  keywords VARCHAR(255),
  content TEXT,
  status TINYINT DEFAULT 1,
  create_time DATETIME
);

CREATE TABLE IF NOT EXISTS operation_log (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT,
  username VARCHAR(50),
  action VARCHAR(50),
  detail VARCHAR(500),
  create_time DATETIME
);

-- ========== 用户 API 配置中心与收费形式 ==========
CREATE TABLE IF NOT EXISTS user_api_config (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL UNIQUE,
  provider VARCHAR(32) DEFAULT 'deepseek',
  api_key VARCHAR(512),
  base_url VARCHAR(256),
  model VARCHAR(80),
  billing_mode VARCHAR(24) DEFAULT 'FREE',
  quota INT DEFAULT 20,
  used_count INT DEFAULT 0,
  balance DECIMAL(10,2) DEFAULT 0,
  unit_price DECIMAL(10,4) DEFAULT 0.02,
  status TINYINT DEFAULT 1,
  remark VARCHAR(255),
  create_time DATETIME,
  update_time DATETIME
);

CREATE TABLE IF NOT EXISTS ai_usage_record (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT,
  username VARCHAR(50),
  chat_type VARCHAR(20),
  provider VARCHAR(32),
  model VARCHAR(80),
  billing_mode VARCHAR(24),
  source VARCHAR(20),
  prompt_tokens INT DEFAULT 0,
  completion_tokens INT DEFAULT 0,
  total_tokens INT DEFAULT 0,
  cost DECIMAL(10,4) DEFAULT 0,
  charged TINYINT DEFAULT 0,
  success TINYINT DEFAULT 1,
  message VARCHAR(255),
  create_time DATETIME
);
