-- =============================================================
-- 基于 Spring Boot 与 Spring AI 的学科竞赛管理服务系统
-- 数据库建表与初始化数据脚本（MySQL 8.0+）
-- 作者：wx
-- 使用说明：
--   1. 可直接执行本文件（会创建数据库 competition_manager）；
--   2. 也可只启动项目，由 application.yaml 中的 spring.sql.init 自动建表与初始化数据。
-- 默认账号：admin / Aa!123（管理员）；student01 ~ student08 / Aa!123（学生）
-- =============================================================
CREATE DATABASE IF NOT EXISTS competition_manager DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE competition_manager;

SET NAMES utf8mb4;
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

-- ========== 用户与角色 ==========
INSERT IGNORE INTO sys_user (id,username,password,salt,real_name,role,college,student_no,phone,email,status,fail_count,lock_until,last_login,create_time,update_time) VALUES (1,'admin','adc0e5cf9a4ad7724b450f934e001f554af55c0075b0ee4f3c8ab65bb42f8fd6','73053df63951c44e','wx','ADMIN','创新创业学院',NULL,'13800000001','wx@example.edu.cn',1,0,NULL,NULL,'2026-09-01 09:00:00','2026-12-23 09:00:00');
INSERT IGNORE INTO sys_user (id,username,password,salt,real_name,role,college,student_no,phone,email,status,fail_count,lock_until,last_login,create_time,update_time) VALUES (2,'student01','075562f33dbaf21ca3d7be21c388c6e65b62dde9c856aa2abc46a59874de8f38','0ab6e9f32b936383','林知夏','STUDENT','计算机与人工智能学院','2023010101','13800000011','linzhixia@example.edu.cn',1,0,NULL,NULL,'2026-09-01 09:00:00','2026-12-23 09:00:00');
INSERT IGNORE INTO sys_user (id,username,password,salt,real_name,role,college,student_no,phone,email,status,fail_count,lock_until,last_login,create_time,update_time) VALUES (3,'student02','6b964a530c4d8a62601b0182fa44d1f277e26a28d2b34147603a5e66cb85d456','3c314805cba7359f','陈嘉言','STUDENT','经济与管理学院','2023010102','13800000012','chenjiayan@example.edu.cn',1,0,NULL,NULL,'2026-09-01 09:00:00','2026-12-23 09:00:00');
INSERT IGNORE INTO sys_user (id,username,password,salt,real_name,role,college,student_no,phone,email,status,fail_count,lock_until,last_login,create_time,update_time) VALUES (4,'student03','672c0339f311b9bd7a72f1d1756d248a19a89811d02f3b39a422b82f40d24749','656c819ac8dfba5b','苏晚晴','STUDENT','艺术与传媒学院','2023010103','13800000013','suwanqing@example.edu.cn',1,0,NULL,NULL,'2026-09-01 09:00:00','2026-12-23 09:00:00');
INSERT IGNORE INTO sys_user (id,username,password,salt,real_name,role,college,student_no,phone,email,status,fail_count,lock_until,last_login,create_time,update_time) VALUES (5,'student04','d2b4be271b068746637227acda5e40e046c1da1d9fcd86dfb0333b7c10182ede','5824cddf7b15c0ee','周予安','STUDENT','机械与能源工程学院','2023010104','13800000014','zhouyuan@example.edu.cn',1,0,NULL,NULL,'2026-09-01 09:00:00','2026-12-23 09:00:00');
INSERT IGNORE INTO sys_user (id,username,password,salt,real_name,role,college,student_no,phone,email,status,fail_count,lock_until,last_login,create_time,update_time) VALUES (6,'student05','9027fcbb7367fec15b0aab0be6a09fa858f688f213eb39e873923c42bf10f953','8dc0b8f028bb0ecc','沈清和','STUDENT','生物与医药学院','2023010105','13800000015','shenqinghe@example.edu.cn',1,0,NULL,NULL,'2026-09-01 09:00:00','2026-12-23 09:00:00');
INSERT IGNORE INTO sys_user (id,username,password,salt,real_name,role,college,student_no,phone,email,status,fail_count,lock_until,last_login,create_time,update_time) VALUES (7,'student06','e1ca000d87a9fd6fabf0de1eb0c827b71fb1d8054840b26f0fe5ee3d108b4213','fab671be936d8e7b','顾星河','STUDENT','材料科学与工程学院','2023010106','13800000016','guxinghe@example.edu.cn',1,0,NULL,NULL,'2026-09-01 09:00:00','2026-12-23 09:00:00');
INSERT IGNORE INTO sys_user (id,username,password,salt,real_name,role,college,student_no,phone,email,status,fail_count,lock_until,last_login,create_time,update_time) VALUES (8,'student07','abb8c4af5466c01858b7e78d5f0344e1a00eba37ddc5cb86f03c4d93d775a619','27b12e18d5b39f03','陆时雨','STUDENT','计算机与人工智能学院','2023010107','13800000017','lushiyu@example.edu.cn',1,0,NULL,NULL,'2026-09-01 09:00:00','2026-12-23 09:00:00');
INSERT IGNORE INTO sys_user (id,username,password,salt,real_name,role,college,student_no,phone,email,status,fail_count,lock_until,last_login,create_time,update_time) VALUES (9,'student08','666a125747e787dfbbcc21b4839899bf3c58de9895ca11bb64cc074e1b9c93ac','097099cd96e4c975','江念安','STUDENT','经济与管理学院','2023010108','13800000018','jiangnianan@example.edu.cn',1,0,NULL,NULL,'2026-09-01 09:00:00','2026-12-23 09:00:00');
-- ========== 竞赛与赛道 ==========
INSERT IGNORE INTO competition (id,code,name,type,level,year,organizer,start_time,end_time,signup_start,signup_end,submit_deadline,quota,registered_count,requirement,leave_note,description,status,create_by,create_time,update_time) VALUES (1,'COMP2026001','2026年大学生创新创业大赛校内选拔赛','创新创业竞赛','校级','2026','创新创业学院','2027-03-01 09:00:00','2027-03-20 18:00:00','2026-12-01 09:00:00','2027-01-15 18:00:00','2027-01-10 18:00:00',50,4,'面向全校在校学生，以团队形式报名，每队 3—8 人，鼓励跨学院、跨专业组队；参赛项目须为原创，不得抄袭或侵犯他人知识产权；项目应具备一定的创新性、可行性和社会价值。','报名并按要求提交完整参赛材料的团队成员，在竞赛培训、路演及正式比赛期间按学校教学管理规定办理公假，公假单由创新创业学院统一出具，任课教师不得因此扣减平时成绩。','大赛设高教主赛道、青年红色筑梦之旅赛道和产业命题赛道，按赛道与组别分别评审。参赛团队须在规定时间内完成报名并上传商业计划书（Word）、路演 PPT（PDF）及佐证材料，逾期系统自动关闭提交入口。','报名中',1,'2026-11-20 10:00:00','2026-12-23 09:00:00');
INSERT IGNORE INTO competition (id,code,name,type,level,year,organizer,start_time,end_time,signup_start,signup_end,submit_deadline,quota,registered_count,requirement,leave_note,description,status,create_by,create_time,update_time) VALUES (2,'COMP2026002','2026年广东省大学生计算机设计大赛校内选拔赛','学科专业竞赛','省级','2026','计算机与人工智能学院','2027-04-10 09:00:00','2027-04-12 18:00:00','2026-12-10 09:00:00','2027-01-20 18:00:00','2027-01-18 18:00:00',30,3,'全日制在校本科生均可报名，每个作品限报 1—5 人，指导教师不超过 2 人；作品须为原创，申报材料须真实完整；同一作品不得重复参加其他赛道。','入围省赛现场答辩的团队成员及指导教师，按学校规定办理公假。','对接中国大学生计算机设计大赛，设软件应用与开发、人工智能应用等赛道，重点考察作品的技术实现、创新水平与应用价值。','报名中',1,'2026-11-20 10:00:00','2026-12-23 09:00:00');
INSERT IGNORE INTO competition (id,code,name,type,level,year,organizer,start_time,end_time,signup_start,signup_end,submit_deadline,quota,registered_count,requirement,leave_note,description,status,create_by,create_time,update_time) VALUES (3,'COMP2026003','全国大学生数学建模竞赛校内选拔赛','学科专业竞赛','国家级','2026','基础教学部','2026-09-10 08:00:00','2026-09-13 20:00:00','2026-09-01 09:00:00','2026-09-30 18:00:00','2026-09-30 18:00:00',40,3,'以 3 人团队形式参赛，队员须为我校全日制本科生；同一学生只能参加一个队；参赛论文须独立完成，不得抄袭。','参加校内选拔赛并完成论文提交的队员，竞赛期间按公假处理。','选拔优秀团队代表学校参加全国大学生数学建模竞赛，赛题覆盖优化模型、预测模型、评价模型等方向。','已公示',1,'2026-11-20 10:00:00','2026-12-23 09:00:00');
INSERT IGNORE INTO competition (id,code,name,type,level,year,organizer,start_time,end_time,signup_start,signup_end,submit_deadline,quota,registered_count,requirement,leave_note,description,status,create_by,create_time,update_time) VALUES (4,'COMP2026004','2026年“挑战杯”大学生课外学术科技作品竞赛','科技作品竞赛','省级','2026','校团委','2026-11-01 09:00:00','2026-11-30 18:00:00','2026-08-01 09:00:00','2026-09-15 18:00:00','2026-09-10 18:00:00',20,3,'申报作品须为 2025 年 9 月以后完成的课外学术科技或社会实践活动成果，可分为个人作品和集体作品，集体作品作者不超过 8 人。','入围省赛答辩的团队成员按学校规定办理公假。','聚焦科技发明制作、哲学社会科学类社会调查报告等类别，鼓励学生结合专业开展调查研究与科技攻关。','已公示',1,'2026-11-20 10:00:00','2026-12-23 09:00:00');
INSERT IGNORE INTO competition (id,code,name,type,level,year,organizer,start_time,end_time,signup_start,signup_end,submit_deadline,quota,registered_count,requirement,leave_note,description,status,create_by,create_time,update_time) VALUES (5,'COMP2026005','2027年全国大学生电子商务“创新、创意及创业”挑战赛校内选拔','创新创业竞赛','国家级','2027','经济与管理学院','2027-04-01 09:00:00','2027-04-30 18:00:00','2027-01-05 09:00:00','2027-02-20 18:00:00','2027-02-15 18:00:00',25,0,'以团队形式参赛，每队 3—5 人，设 1 名队长；参赛作品须围绕电子商务领域的创新、创意及创业主题。','晋级省赛的团队成员按学校规定办理公假。','大赛旨在激发大学生电子商务创新意识，培养团队协作与创业实践能力。','筹备中',1,'2026-11-20 10:00:00','2026-12-23 09:00:00');
INSERT IGNORE INTO competition (id,code,name,type,level,year,organizer,start_time,end_time,signup_start,signup_end,submit_deadline,quota,registered_count,requirement,leave_note,description,status,create_by,create_time,update_time) VALUES (6,'COMP2026006','2026年广东省大学生广告艺术大赛','学科专业竞赛','省级','2026','艺术与传媒学院','2026-12-26 09:00:00','2027-01-10 18:00:00','2026-12-15 09:00:00','2026-12-25 18:00:00','2026-12-25 18:00:00',3,3,'面向全校学生征集平面、视频、动画类广告作品，个人或团队（不超过 3 人）均可参赛。','参赛及获奖学生按学校规定办理公假。','以创意广告作品为载体，提升学生艺术设计能力与品牌传播素养。','已满',1,'2026-11-20 10:00:00','2026-12-23 09:00:00');
INSERT IGNORE INTO competition_track (id,competition_id,name,group_name,quota,weight_template,status,create_time) VALUES (1,1,'高教主赛道','本科生创意组',30,'项目创新性25+商业价值与可行性20+团队协作与执行力15+社会价值与带动就业20+现场表达与答辩20','启用','2026-11-20 10:10:00');
INSERT IGNORE INTO competition_track (id,competition_id,name,group_name,quota,weight_template,status,create_time) VALUES (2,1,'高教主赛道','研究生创意组',10,'项目创新性25+商业价值与可行性20+团队协作与执行力15+社会价值与带动就业20+现场表达与答辩20','启用','2026-11-20 10:10:00');
INSERT IGNORE INTO competition_track (id,competition_id,name,group_name,quota,weight_template,status,create_time) VALUES (3,1,'青年红色筑梦之旅赛道','公益组',10,'项目创新性25+商业价值与可行性20+团队协作与执行力15+社会价值与带动就业20+现场表达与答辩20','启用','2026-11-20 10:10:00');
INSERT IGNORE INTO competition_track (id,competition_id,name,group_name,quota,weight_template,status,create_time) VALUES (4,1,'产业命题赛道','本科生创意组',10,'项目创新性25+商业价值与可行性20+团队协作与执行力15+社会价值与带动就业20+现场表达与答辩20','启用','2026-11-20 10:10:00');
INSERT IGNORE INTO competition_track (id,competition_id,name,group_name,quota,weight_template,status,create_time) VALUES (5,2,'软件应用与开发','本科组',20,'项目创新性25+商业价值与可行性20+团队协作与执行力15+社会价值与带动就业20+现场表达与答辩20','启用','2026-12-10 09:10:00');
INSERT IGNORE INTO competition_track (id,competition_id,name,group_name,quota,weight_template,status,create_time) VALUES (6,2,'人工智能应用','本科组',10,'项目创新性25+商业价值与可行性20+团队协作与执行力15+社会价值与带动就业20+现场表达与答辩20','启用','2026-12-10 09:10:00');
INSERT IGNORE INTO competition_track (id,competition_id,name,group_name,quota,weight_template,status,create_time) VALUES (7,3,'数学建模','本科组',40,'项目创新性25+商业价值与可行性20+团队协作与执行力15+社会价值与带动就业20+现场表达与答辩20','启用','2026-09-01 09:10:00');
INSERT IGNORE INTO competition_track (id,competition_id,name,group_name,quota,weight_template,status,create_time) VALUES (8,4,'科技发明制作','本科组',12,'项目创新性25+商业价值与可行性20+团队协作与执行力15+社会价值与带动就业20+现场表达与答辩20','启用','2026-08-01 09:10:00');
INSERT IGNORE INTO competition_track (id,competition_id,name,group_name,quota,weight_template,status,create_time) VALUES (9,4,'哲学社会科学类社会调查报告','本科组',8,'项目创新性25+商业价值与可行性20+团队协作与执行力15+社会价值与带动就业20+现场表达与答辩20','启用','2026-08-01 09:10:00');
INSERT IGNORE INTO competition_track (id,competition_id,name,group_name,quota,weight_template,status,create_time) VALUES (10,5,'电子商务创新','本科组',15,'项目创新性25+商业价值与可行性20+团队协作与执行力15+社会价值与带动就业20+现场表达与答辩20','启用','2026-12-01 09:00:00');
INSERT IGNORE INTO competition_track (id,competition_id,name,group_name,quota,weight_template,status,create_time) VALUES (11,6,'广告设计','本科组',3,'项目创新性25+商业价值与可行性20+团队协作与执行力15+社会价值与带动就业20+现场表达与答辩20','启用','2026-12-15 09:00:00');
-- ========== 报名与团队 ==========
INSERT IGNORE INTO registration (id,code,competition_id,track_id,user_id,project_name,team_name,track,group_name,college,leader_name,advisor,team_size,contact_phone,intro,stage,status,final_score,award_level,rank_no,return_count,signup_time,update_time) VALUES (1,'PRJ2026001',1,1,2,'智巡田畴——面向丘陵山地的多光谱农田巡检无人机系统','智巡田畴团队','高教主赛道','本科生创意组','计算机与人工智能学院','林知夏','吴志远、林知远',5,'13800000011','本项目面向丘陵山地种植户，研制一套低成本农田巡检无人机系统。系统由多旋翼飞行平台、多光谱成像载荷与地面数据平台三部分组成，可自动完成航线规划、定点悬停拍摄与图像拼接，输出作物长势分布图与疑似病虫害预警区域，帮助种植户把巡田时间从每天数小时压缩到二十分钟以内。','原型开发','待审查',NULL,NULL,NULL,0,'2026-12-15 10:30:00','2026-12-15 10:30:00');
INSERT IGNORE INTO registration (id,code,competition_id,track_id,user_id,project_name,team_name,track,group_name,college,leader_name,advisor,team_size,contact_phone,intro,stage,status,final_score,award_level,rank_no,return_count,signup_time,update_time) VALUES (2,'PRJ2026002',1,1,3,'校园二手图书循环交易平台','青禾循环团队','高教主赛道','本科生创意组','经济与管理学院','陈嘉言','吴志远',4,'13800000012','本项目搭建面向高校学生的二手图书循环交易平台，提供扫码估价、信用担保、校内自提点与教材回收服务。平台通过统一的品相分级标准和履约保障机制，降低二手教材交易中的信息不对称，提高教材循环利用率，倡导绿色低碳的校园消费方式。','方案设计','审查通过',NULL,NULL,NULL,0,'2026-12-15 10:30:00','2026-12-15 10:30:00');
INSERT IGNORE INTO registration (id,code,competition_id,track_id,user_id,project_name,team_name,track,group_name,college,leader_name,advisor,team_size,contact_phone,intro,stage,status,final_score,award_level,rank_no,return_count,signup_time,update_time) VALUES (3,'PRJ2026003',1,3,4,'非遗焕新——数字文创赋能岭南传统工艺','非遗焕新团队','青年红色筑梦之旅赛道','公益组','艺术与传媒学院','苏晚晴','古婉露',4,'13800000013','本项目以岭南传统工艺为对象，建设数字化纹样素材库与青年设计师共创平台，开发文创产品与研学课程。项目通过记录老手艺人的技艺流程，将其转化为可授权使用的数字素材，帮助传统工艺走进校园与文旅场景，带动手艺人增收。','方案设计','审查通过',NULL,NULL,NULL,0,'2026-12-15 10:30:00','2026-12-15 10:30:00');
INSERT IGNORE INTO registration (id,code,competition_id,track_id,user_id,project_name,team_name,track,group_name,college,leader_name,advisor,team_size,contact_phone,intro,stage,status,final_score,award_level,rank_no,return_count,signup_time,update_time) VALUES (4,'PRJ2026004',1,1,5,'面向视障人群的智能语音导航应用','声途科技团队','高教主赛道','本科生创意组','机械与能源工程学院','周予安','吴志远',3,'13800000014','本项目研发一款面向视障人群的室内外智能语音导航应用，结合蓝牙信标与手机传感器实现路径播报、障碍提醒与公交到站提示，帮助视障用户更安全地独立出行。目前已完成核心导航流程的原型验证并开展小范围用户测试。','原型开发','审查退回',NULL,NULL,NULL,1,'2026-12-15 10:30:00','2026-12-15 10:30:00');
INSERT IGNORE INTO registration (id,code,competition_id,track_id,user_id,project_name,team_name,track,group_name,college,leader_name,advisor,team_size,contact_phone,intro,stage,status,final_score,award_level,rank_no,return_count,signup_time,update_time) VALUES (5,'PRJ2026005',2,5,6,'基于深度学习的农作物病害识别系统','禾芯智检团队','软件应用与开发','本科组','生物与医药学院','沈清和','林知远',4,'13800000015','本作品面向基层农技人员和种植户，开发基于深度学习的农作物病害识别系统。用户通过手机拍摄叶片照片即可获得病害类别、置信度与防治建议，系统同时提供病害分布统计与专家远程复核功能，降低基层病害诊断门槛。','原型开发','审查通过',NULL,NULL,NULL,0,'2026-12-15 10:30:00','2026-12-15 10:30:00');
INSERT IGNORE INTO registration (id,code,competition_id,track_id,user_id,project_name,team_name,track,group_name,college,leader_name,advisor,team_size,contact_phone,intro,stage,status,final_score,award_level,rank_no,return_count,signup_time,update_time) VALUES (6,'PRJ2026006',2,6,8,'AI辅助的古籍文字识别与整理平台','墨韵智能团队','人工智能应用','本科组','计算机与人工智能学院','陆时雨','林知远',3,'13800000017','本作品针对古籍整理过程中人工录入效率低、异体字识别难的问题，构建古籍文字识别与整理平台，支持版面分析、异体字归一、标点校对和人名校验，辅助整理人员完成从扫描图像到结构化文本的全流程处理。','方案设计','审查通过',NULL,NULL,NULL,0,'2026-12-15 10:30:00','2026-12-15 10:30:00');
INSERT IGNORE INTO registration (id,code,competition_id,track_id,user_id,project_name,team_name,track,group_name,college,leader_name,advisor,team_size,contact_phone,intro,stage,status,final_score,award_level,rank_no,return_count,signup_time,update_time) VALUES (7,'PRJ2026007',2,5,7,'低功耗智能环境监测终端','绿脉感知团队','软件应用与开发','本科组','材料科学与工程学院','顾星河','黄一鸣',3,'13800000016','本作品设计一款低功耗智能环境监测终端，集成温湿度、颗粒物与噪声传感器，采用太阳能辅助供电与窄带物联网通信，可在校园、社区和农业大棚等场景连续采集环境数据，并通过云平台进行可视化展示与阈值告警。','创意构想','待审查',NULL,NULL,NULL,0,'2026-12-15 10:30:00','2026-12-15 10:30:00');
INSERT IGNORE INTO registration (id,code,competition_id,track_id,user_id,project_name,team_name,track,group_name,college,leader_name,advisor,team_size,contact_phone,intro,stage,status,final_score,award_level,rank_no,return_count,signup_time,update_time) VALUES (8,'PRJ2026008',3,7,2,'城市共享单车潮汐调度优化模型','数析出行团队','数学建模','本科组','计算机与人工智能学院','林知夏','林知远',3,'13800000011','针对城市共享单车早晚高峰潮汐现象，建立基于时空需求预测与运力调度的多目标优化模型。通过历史骑行数据分析各站点净流量，以调度车辆行驶距离最短和用户缺车率最低为目标，给出调度方案并用真实数据进行仿真验证。','中试验证','获奖',78.54,'二等奖',2,0,'2026-09-12 10:00:00','2026-09-12 10:00:00');
INSERT IGNORE INTO registration (id,code,competition_id,track_id,user_id,project_name,team_name,track,group_name,college,leader_name,advisor,team_size,contact_phone,intro,stage,status,final_score,award_level,rank_no,return_count,signup_time,update_time) VALUES (9,'PRJ2026009',3,7,3,'多目标条件下的应急物资配送路径优化','运筹决策团队','数学建模','本科组','经济与管理学院','陈嘉言','吴志远',3,'13800000012','针对自然灾害发生后应急物资配送的时效性与公平性问题，构建多目标路径优化模型，综合考虑配送时间、运输成本与受灾点需求满足率，设计改进启发式算法求解，并通过算例对比验证模型的有效性与稳定性。','中试验证','获奖',86.24,'一等奖',1,0,'2026-09-12 10:00:00','2026-09-12 10:00:00');
INSERT IGNORE INTO registration (id,code,competition_id,track_id,user_id,project_name,team_name,track,group_name,college,leader_name,advisor,team_size,contact_phone,intro,stage,status,final_score,award_level,rank_no,return_count,signup_time,update_time) VALUES (10,'PRJ2026010',3,7,5,'基于元胞自动机的城市交通拥堵仿真','交通仿真团队','数学建模','本科组','机械与能源工程学院','周予安','林知远',3,'13800000014','本项目建立基于元胞自动机的城市道路交叉口交通流仿真模型，模拟不同信号配时方案下的车辆排队长度与通行效率，分析拥堵形成机理并提出配时优化建议，为城市交通精细化管理提供参考。','方案设计','获奖',69.87,'三等奖',3,0,'2026-09-12 10:00:00','2026-09-12 10:00:00');
INSERT IGNORE INTO registration (id,code,competition_id,track_id,user_id,project_name,team_name,track,group_name,college,leader_name,advisor,team_size,contact_phone,intro,stage,status,final_score,award_level,rank_no,return_count,signup_time,update_time) VALUES (11,'PRJ2026011',4,9,2,'面向乡村振兴的农产品品牌数字化服务体系研究','乡约品牌团队','哲学社会科学类社会调查报告','本科组','计算机与人工智能学院','林知夏','古婉露',4,'13800000011','本项目围绕乡村振兴背景下农产品品牌建设难题，通过实地调研与案例分析，总结县域农产品品牌在数字化传播、电商运营和溯源管理方面的现实困境，提出一套包含品牌定位、内容运营与质量溯源的数字化服务体系。','中试验证','获奖',84.04,'二等奖',2,0,'2026-09-05 10:00:00','2026-09-05 10:00:00');
INSERT IGNORE INTO registration (id,code,competition_id,track_id,user_id,project_name,team_name,track,group_name,college,leader_name,advisor,team_size,contact_phone,intro,stage,status,final_score,award_level,rank_no,return_count,signup_time,update_time) VALUES (12,'PRJ2026012',4,9,4,'岭南非遗数字化保护与传播路径调研','非遗调研团队','哲学社会科学类社会调查报告','本科组','艺术与传媒学院','苏晚晴','古婉露',4,'13800000013','本项目以岭南地区多项非物质文化遗产为调研对象，综合采用访谈、问卷与内容分析方法，梳理非遗项目在数字化记录、传播渠道和青年受众触达方面的现状，提出校地协同的非遗数字化保护与传播路径建议。','中试验证','获奖',89.14,'一等奖',1,0,'2026-09-05 10:00:00','2026-09-05 10:00:00');
INSERT IGNORE INTO registration (id,code,competition_id,track_id,user_id,project_name,team_name,track,group_name,college,leader_name,advisor,team_size,contact_phone,intro,stage,status,final_score,award_level,rank_no,return_count,signup_time,update_time) VALUES (13,'PRJ2026013',4,9,6,'校园环境监测数据驱动的低碳行为引导机制调研','绿脉调研团队','哲学社会科学类社会调查报告','本科组','生物与医药学院','沈清和','黄一鸣',3,'13800000015','本项目以校园环境监测数据为基础，结合问卷调查与行为实验，分析学生在用电、出行、垃圾分类等场景中的低碳行为特征与影响因素，提出数据驱动的低碳行为引导机制与校园治理建议。','中试验证','获奖',79.71,'三等奖',3,0,'2026-09-05 10:00:00','2026-09-05 10:00:00');
INSERT IGNORE INTO registration (id,code,competition_id,track_id,user_id,project_name,team_name,track,group_name,college,leader_name,advisor,team_size,contact_phone,intro,stage,status,final_score,award_level,rank_no,return_count,signup_time,update_time) VALUES (14,'PRJ2026014',6,11,7,'“绿动校园”环保主题系列海报设计','绿动创意团队','广告设计','本科组','材料科学与工程学院','顾星河','古婉露',2,'13800000016','本作品围绕绿色低碳校园生活主题，设计系列公益广告海报，以 recyclable 日常物品为视觉元素，通过简洁的图形语言和鲜明的色彩对比传递节约资源、垃圾分类与低碳出行的理念，适用于校园公共空间张贴与线上传播。','创意构想','待审查',NULL,NULL,NULL,0,'2026-12-18 14:20:00','2026-12-18 14:20:00');
INSERT IGNORE INTO registration (id,code,competition_id,track_id,user_id,project_name,team_name,track,group_name,college,leader_name,advisor,team_size,contact_phone,intro,stage,status,final_score,award_level,rank_no,return_count,signup_time,update_time) VALUES (15,'PRJ2026015',6,11,8,'“绿动校园”环保主题系列海报设计','绿动创意团队','广告设计','本科组','经济与管理学院','江念安','古婉露',2,'13800000018','本作品围绕绿色低碳校园生活主题，设计系列公益广告海报。作品以可回收日常物品为视觉元素，通过简洁的图形语言和鲜明的色彩对比传递节约资源、垃圾分类与低碳出行的理念，适用于校园公共空间张贴与线上传播。','创意构想','待审查',NULL,NULL,NULL,0,'2026-12-18 14:20:00','2026-12-18 14:20:00');
INSERT IGNORE INTO registration (id,code,competition_id,track_id,user_id,project_name,team_name,track,group_name,college,leader_name,advisor,team_size,contact_phone,intro,stage,status,final_score,award_level,rank_no,return_count,signup_time,update_time) VALUES (16,'PRJ2026016',6,11,6,'“绿动校园”环保主题系列海报设计','绿动创意团队','广告设计','本科组','生物与医药学院','沈清和','古婉露',2,'13800000015','本作品围绕绿色低碳校园生活主题，设计系列公益广告海报，以 recyclable 日常物品为视觉元素，通过简洁的图形语言和鲜明的色彩对比传递节约资源、垃圾分类与低碳出行的理念，适用于校园公共空间张贴与线上传播。','创意构想','待审查',NULL,NULL,NULL,0,'2026-12-18 14:20:00','2026-12-18 14:20:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (1,1,'林知夏','2023010101','项目负责人','统筹项目整体推进与进度管理','2026-12-15 11:00:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (2,1,'陈嘉言','2023010102','市场运营','负责需求调研与推广方案','2026-12-15 11:00:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (3,1,'周予安','2023010104','技术研发','负责飞行平台与载荷调试','2026-12-15 11:00:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (4,1,'苏晚晴','2023010103','视觉设计','负责界面与展示材料设计','2026-12-15 11:00:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (5,2,'陈嘉言','2023010102','项目负责人','统筹平台规划与运营','2026-12-15 11:00:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (6,2,'林知夏','2023010101','技术研发','负责系统架构与核心开发','2026-12-15 11:00:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (7,2,'江念安','2023010108','市场运营','负责校园推广与商家合作','2026-12-15 11:00:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (8,3,'苏晚晴','2023010103','项目负责人','负责项目策划与文创设计','2026-12-15 11:00:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (9,3,'江念安','2023010108','市场运营','负责研学课程与渠道对接','2026-12-15 11:00:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (10,3,'林知夏','2023010101','技术研发','负责数字素材库建设','2026-12-15 11:00:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (11,4,'周予安','2023010104','项目负责人','负责产品设计与原型开发','2026-12-15 11:00:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (12,4,'顾星河','2023010106','技术研发','负责硬件与定位模块调试','2026-12-15 11:00:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (13,4,'江念安','2023010108','资料研究','负责用户访谈与资料整理','2026-12-15 11:00:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (14,5,'沈清和','2023010105','项目负责人','负责模型训练与系统集成','2026-12-15 11:00:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (15,5,'陆时雨','2023010107','技术研发','负责移动端开发','2026-12-15 11:00:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (16,5,'顾星河','2023010106','资料研究','负责病害样本采集与标注','2026-12-15 11:00:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (17,6,'陆时雨','2023010107','项目负责人','负责算法选型与系统实现','2026-12-15 11:00:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (18,6,'林知夏','2023010101','技术研发','负责前端与接入层开发','2026-12-15 11:00:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (19,6,'江念安','2023010108','资料研究','负责古籍语料整理','2026-12-15 11:00:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (20,8,'林知夏','2023010101','项目负责人','负责建模与论文撰写','2026-09-12 10:30:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (21,8,'陈嘉言','2023010102','市场运营','负责数据分析与报告整理','2026-09-12 10:30:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (22,8,'顾星河','2023010106','技术研发','负责仿真程序实现','2026-09-12 10:30:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (23,9,'陈嘉言','2023010102','项目负责人','负责模型构建与算法求解','2026-09-12 10:30:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (24,9,'林知夏','2023010101','技术研发','负责算例仿真验证','2026-09-12 10:30:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (25,9,'江念安','2023010108','资料研究','负责文献综述与数据收集','2026-09-12 10:30:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (26,10,'周予安','2023010104','项目负责人','负责交通仿真建模','2026-09-12 10:30:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (27,10,'沈清和','2023010105','资料研究','负责交通调查与数据处理','2026-09-12 10:30:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (28,10,'陆时雨','2023010107','技术研发','负责仿真程序开发','2026-09-12 10:30:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (29,11,'林知夏','2023010101','项目负责人','负责调研设计与报告撰写','2026-09-12 10:30:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (30,11,'陈嘉言','2023010102','资料研究','负责访谈与案例分析','2026-09-12 10:30:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (31,11,'苏晚晴','2023010103','视觉设计','负责品牌视觉与传播方案','2026-09-12 10:30:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (32,12,'苏晚晴','2023010103','项目负责人','负责调研统筹与报告撰写','2026-09-12 10:30:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (33,13,'沈清和','2023010105','项目负责人','负责终端原型设计与开发','2026-09-12 10:30:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (34,13,'顾星河','2023010106','技术研发','负责传感器驱动与调试','2026-09-12 10:30:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (35,13,'陆时雨','2023010107','技术研发','负责数据平台开发','2026-09-12 10:30:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (36,14,'顾星河','2023010106','项目负责人','负责海报创意与设计','2026-12-15 11:00:00');
INSERT IGNORE INTO team_member (id,registration_id,name,student_no,role,duty,join_time) VALUES (37,14,'江念安','2023010108','视觉设计','负责版式与文案','2026-12-15 11:00:00');
-- ========== 参赛材料 ==========
INSERT IGNORE INTO material (id,registration_id,competition_id,user_id,material_type,file_name,original_name,file_path,file_size,file_ext,version,status,review_comment,upload_time,update_time) VALUES (1,1,1,2,'BP','bp_sample.docx','智巡田畴-商业计划书V2.docx','demo/bp_sample.docx',1416,'docx',2,'已提交',NULL,'2027-01-02 10:20:00','2027-01-05 16:40:00');
INSERT IGNORE INTO material (id,registration_id,competition_id,user_id,material_type,file_name,original_name,file_path,file_size,file_ext,version,status,review_comment,upload_time,update_time) VALUES (2,1,1,2,'PPT','ppt_sample.pdf','智巡田畴-路演PPT.pdf','demo/ppt_sample.pdf',615,'pdf',1,'已提交',NULL,'2027-01-05 16:45:00','2027-01-05 16:45:00');
INSERT IGNORE INTO material (id,registration_id,competition_id,user_id,material_type,file_name,original_name,file_path,file_size,file_ext,version,status,review_comment,upload_time,update_time) VALUES (3,2,1,3,'BP','bp_sample.docx','校园二手图书循环交易平台-商业计划书.docx','demo/bp_sample.docx',1416,'docx',1,'已审核','材料完整，格式规范','2026-12-20 09:30:00','2026-12-21 10:00:00');
INSERT IGNORE INTO material (id,registration_id,competition_id,user_id,material_type,file_name,original_name,file_path,file_size,file_ext,version,status,review_comment,upload_time,update_time) VALUES (4,2,1,3,'PPT','ppt_sample.pdf','校园二手图书循环交易平台-路演PPT.pdf','demo/ppt_sample.pdf',615,'pdf',1,'已审核','材料完整，格式规范','2026-12-20 09:35:00','2026-12-21 10:00:00');
INSERT IGNORE INTO material (id,registration_id,competition_id,user_id,material_type,file_name,original_name,file_path,file_size,file_ext,version,status,review_comment,upload_time,update_time) VALUES (5,2,1,3,'PROOF','proof_sample.pdf','校园二手图书循环平台-软著受理证明.pdf','demo/proof_sample.pdf',604,'pdf',1,'已审核','材料完整，格式规范','2026-12-20 09:40:00','2026-12-21 10:00:00');
INSERT IGNORE INTO material (id,registration_id,competition_id,user_id,material_type,file_name,original_name,file_path,file_size,file_ext,version,status,review_comment,upload_time,update_time) VALUES (6,3,1,4,'BP','bp_sample.docx','非遗焕新-商业计划书.docx','demo/bp_sample.docx',1416,'docx',1,'已审核',NULL,'2026-12-18 14:10:00','2026-12-19 09:10:00');
INSERT IGNORE INTO material (id,registration_id,competition_id,user_id,material_type,file_name,original_name,file_path,file_size,file_ext,version,status,review_comment,upload_time,update_time) VALUES (7,3,1,4,'PPT','ppt_sample.pdf','非遗焕新-路演PPT.pdf','demo/ppt_sample.pdf',615,'pdf',1,'已审核',NULL,'2026-12-18 14:15:00','2026-12-19 09:10:00');
INSERT IGNORE INTO material (id,registration_id,competition_id,user_id,material_type,file_name,original_name,file_path,file_size,file_ext,version,status,review_comment,upload_time,update_time) VALUES (8,4,1,5,'BP','bp_sample.docx','声途科技-商业计划书.docx','demo/bp_sample.docx',1416,'docx',1,'需补正','路演 PPT 尚未提交，请于截止前补交','2026-12-19 10:00:00','2026-12-20 11:00:00');
INSERT IGNORE INTO material (id,registration_id,competition_id,user_id,material_type,file_name,original_name,file_path,file_size,file_ext,version,status,review_comment,upload_time,update_time) VALUES (9,5,2,6,'BP','bp_sample.docx','禾芯智检-作品说明书.docx','demo/bp_sample.docx',1416,'docx',1,'已审核',NULL,'2026-12-21 15:00:00','2026-12-22 09:00:00');
INSERT IGNORE INTO material (id,registration_id,competition_id,user_id,material_type,file_name,original_name,file_path,file_size,file_ext,version,status,review_comment,upload_time,update_time) VALUES (10,5,2,6,'PPT','ppt_sample.pdf','禾芯智检-答辩PPT.pdf','demo/ppt_sample.pdf',615,'pdf',1,'已审核',NULL,'2026-12-21 15:05:00','2026-12-22 09:00:00');
INSERT IGNORE INTO material (id,registration_id,competition_id,user_id,material_type,file_name,original_name,file_path,file_size,file_ext,version,status,review_comment,upload_time,update_time) VALUES (11,6,2,8,'BP','bp_sample.docx','墨韵智能-作品说明书.docx','demo/bp_sample.docx',1416,'docx',1,'已提交',NULL,'2027-01-03 10:00:00','2027-01-03 10:00:00');
INSERT IGNORE INTO material (id,registration_id,competition_id,user_id,material_type,file_name,original_name,file_path,file_size,file_ext,version,status,review_comment,upload_time,update_time) VALUES (12,6,2,8,'PPT','ppt_sample.pdf','墨韵智能-答辩PPT.pdf','demo/ppt_sample.pdf',615,'pdf',1,'已提交',NULL,'2027-01-03 10:05:00','2027-01-03 10:05:00');
INSERT IGNORE INTO material (id,registration_id,competition_id,user_id,material_type,file_name,original_name,file_path,file_size,file_ext,version,status,review_comment,upload_time,update_time) VALUES (13,14,6,7,'BP','bp_sample.docx','绿动校园-创意说明.docx','demo/bp_sample.docx',1416,'docx',1,'已提交',NULL,'2026-12-20 16:00:00','2026-12-20 16:00:00');
-- ========== 形式审查与查重 ==========
INSERT IGNORE INTO form_review (id,review_no,registration_id,competition_id,reviewer_id,conclusion,missing_count,invalid_count,return_count,dup_similarity,dup_target_name,dup_conclusion,rule_tips,opinion,review_time) VALUES (1,'RV00001',1,2,1,'通过',0,0,0,0.62,'校园二手图书循环交易平台','未发现重复','','材料齐全，内容完整','2026-12-21 10:05:00');
INSERT IGNORE INTO form_review (id,review_no,registration_id,competition_id,reviewer_id,conclusion,missing_count,invalid_count,return_count,dup_similarity,dup_target_name,dup_conclusion,rule_tips,opinion,review_time) VALUES (2,'RV00002',2,3,1,'通过',0,0,0,0.41,'智巡田畴——面向丘陵山地的多光谱农田巡检无人机系统','未发现重复','','材料齐全，同意进入评审','2026-12-19 09:15:00');
INSERT IGNORE INTO form_review (id,review_no,registration_id,competition_id,reviewer_id,conclusion,missing_count,invalid_count,return_count,dup_similarity,dup_target_name,dup_conclusion,rule_tips,opinion,review_time) VALUES (3,'RV00003',3,4,1,'退回补正',1,0,1,0.38,'智巡田畴——面向丘陵山地的多光谱农田巡检无人机系统','未发现重复','缺少路演 PPT（PDF）','请补交路演 PPT 后重新提交审查','2026-12-20 11:05:00');
INSERT IGNORE INTO form_review (id,review_no,registration_id,competition_id,reviewer_id,conclusion,missing_count,invalid_count,return_count,dup_similarity,dup_target_name,dup_conclusion,rule_tips,opinion,review_time) VALUES (4,'RV00004',4,5,1,'通过',0,0,0,0.35,'AI辅助的古籍文字识别与整理平台','未发现重复','','材料齐全，同意进入评审','2026-12-22 09:05:00');
INSERT IGNORE INTO form_review (id,review_no,registration_id,competition_id,reviewer_id,conclusion,missing_count,invalid_count,return_count,dup_similarity,dup_target_name,dup_conclusion,rule_tips,opinion,review_time) VALUES (5,'RV00005',5,6,1,'通过',0,0,0,0.35,'基于深度学习的农作物病害识别系统','未发现重复','','材料齐全，同意进入评审','2026-12-22 09:10:00');
INSERT IGNORE INTO dup_check (id,registration_id,competition_id,project_code,project_name,target_registration_id,target_code,target_name,jaccard,simhash,similarity,conclusion,scan_time) VALUES (1,14,6,'PRJ2026014','“绿动校园”环保主题系列海报设计',16,'PRJ2026016','“绿动校园”环保主题系列海报设计',1.0,1.0,1.0,'高度疑似重复','2026-12-22 10:30:00');
INSERT IGNORE INTO dup_check (id,registration_id,competition_id,project_code,project_name,target_registration_id,target_code,target_name,jaccard,simhash,similarity,conclusion,scan_time) VALUES (2,15,6,'PRJ2026015','“绿动校园”环保主题系列海报设计',14,'PRJ2026014','“绿动校园”环保主题系列海报设计',0.7941,0.8438,0.814,'需人工复核','2026-12-22 10:30:00');
INSERT IGNORE INTO dup_check (id,registration_id,competition_id,project_code,project_name,target_registration_id,target_code,target_name,jaccard,simhash,similarity,conclusion,scan_time) VALUES (3,16,6,'PRJ2026016','“绿动校园”环保主题系列海报设计',14,'PRJ2026014','“绿动校园”环保主题系列海报设计',1.0,1.0,1.0,'高度疑似重复','2026-12-22 10:30:00');
-- ========== 评审专家与指派 ==========
INSERT IGNORE INTO expert (id,code,name,unit,title,field,sessions,phone,email,assign_count,status,create_time) VALUES (1,'E0001','孙博文','机械与能源工程学院','教授','智能制造与装备、新材料与化工',5,'13800001001','sunbw@example.edu.cn',3,'可用','2026-08-20 09:00:00');
INSERT IGNORE INTO expert (id,code,name,unit,title,field,sessions,phone,email,assign_count,status,create_time) VALUES (2,'E0002','陈望舒','生物与医药学院','副教授','生物医药与健康',4,'13800001002','chenws@example.edu.cn',2,'可用','2026-08-20 09:00:00');
INSERT IGNORE INTO expert (id,code,name,unit,title,field,sessions,phone,email,assign_count,status,create_time) VALUES (3,'E0003','黄一鸣','材料科学与工程学院','研究员','新材料与化工、智能制造与装备',3,'13800001003','huangym@example.edu.cn',3,'可用','2026-08-20 09:00:00');
INSERT IGNORE INTO expert (id,code,name,unit,title,field,sessions,phone,email,assign_count,status,create_time) VALUES (4,'E0004','周雅琴','计算机与人工智能学院','副教授','人工智能与大数据、电子信息与通信',5,'13800001004','zhouyq@example.edu.cn',4,'可用','2026-08-20 09:00:00');
INSERT IGNORE INTO expert (id,code,name,unit,title,field,sessions,phone,email,assign_count,status,create_time) VALUES (5,'E0005','吴志远','经济与管理学院','教授','经济管理与商业模式、乡村振兴与社会服务',3,'13800001005','wuzy@example.edu.cn',3,'可用','2026-08-20 09:00:00');
INSERT IGNORE INTO expert (id,code,name,unit,title,field,sessions,phone,email,assign_count,status,create_time) VALUES (6,'E0006','林知远','计算机与人工智能学院','副教授','软件工程与信息安全、人工智能与大数据',4,'13800001006','linzy@example.edu.cn',2,'可用','2026-08-20 09:00:00');
INSERT IGNORE INTO expert (id,code,name,unit,title,field,sessions,phone,email,assign_count,status,create_time) VALUES (7,'E0007','钱文昭','海创智造科技有限公司','高级工程师','智能制造与装备、电子信息与通信',5,'13800001007','qianwz@example.com',2,'可用','2026-08-20 09:00:00');
INSERT IGNORE INTO expert (id,code,name,unit,title,field,sessions,phone,email,assign_count,status,create_time) VALUES (8,'E0008','岑柏川','云栖创业投资管理有限公司','高级经济师','创业投资与商业模式、经济管理与商业模式',3,'13800001008','cenbc@example.com',3,'可用','2026-08-20 09:00:00');
INSERT IGNORE INTO review_assign (id,code,registration_id,competition_id,expert_id,status,avoid_reason,match_score,assign_time,accept_time,submit_time) VALUES (1,'A00001',2,1,4,'已指派',NULL,2,'2026-12-22 10:00:00',NULL,NULL);
INSERT IGNORE INTO review_assign (id,code,registration_id,competition_id,expert_id,status,avoid_reason,match_score,assign_time,accept_time,submit_time) VALUES (2,'A00002',2,1,5,'已接受',NULL,2,'2026-12-22 10:00:00','2026-12-22 14:00:00',NULL);
INSERT IGNORE INTO review_assign (id,code,registration_id,competition_id,expert_id,status,avoid_reason,match_score,assign_time,accept_time,submit_time) VALUES (3,'A00003',2,1,8,'已指派',NULL,2,'2026-12-22 10:00:00',NULL,NULL);
INSERT IGNORE INTO review_assign (id,code,registration_id,competition_id,expert_id,status,avoid_reason,match_score,assign_time,accept_time,submit_time) VALUES (4,'A00004',8,3,1,'已提交',NULL,2,'2026-10-20 10:00:00','2026-12-22 14:00:00','2026-10-25 16:00:00');
INSERT IGNORE INTO review_assign (id,code,registration_id,competition_id,expert_id,status,avoid_reason,match_score,assign_time,accept_time,submit_time) VALUES (5,'A00005',8,3,4,'已提交',NULL,2,'2026-10-20 10:00:00','2026-12-22 14:00:00','2026-10-25 16:00:00');
INSERT IGNORE INTO review_assign (id,code,registration_id,competition_id,expert_id,status,avoid_reason,match_score,assign_time,accept_time,submit_time) VALUES (6,'A00006',8,3,6,'已提交',NULL,2,'2026-10-20 10:00:00','2026-12-22 14:00:00','2026-10-25 16:00:00');
INSERT IGNORE INTO review_assign (id,code,registration_id,competition_id,expert_id,status,avoid_reason,match_score,assign_time,accept_time,submit_time) VALUES (7,'A00007',9,3,2,'已提交',NULL,2,'2026-10-20 10:00:00','2026-12-22 14:00:00','2026-10-25 16:00:00');
INSERT IGNORE INTO review_assign (id,code,registration_id,competition_id,expert_id,status,avoid_reason,match_score,assign_time,accept_time,submit_time) VALUES (8,'A00008',9,3,5,'已提交',NULL,2,'2026-10-20 10:00:00','2026-12-22 14:00:00','2026-10-25 16:00:00');
INSERT IGNORE INTO review_assign (id,code,registration_id,competition_id,expert_id,status,avoid_reason,match_score,assign_time,accept_time,submit_time) VALUES (9,'A00009',9,3,8,'已提交',NULL,2,'2026-10-20 10:00:00','2026-12-22 14:00:00','2026-10-25 16:00:00');
INSERT IGNORE INTO review_assign (id,code,registration_id,competition_id,expert_id,status,avoid_reason,match_score,assign_time,accept_time,submit_time) VALUES (10,'A00010',10,3,1,'已提交',NULL,2,'2026-10-20 10:00:00','2026-12-22 14:00:00','2026-10-25 16:00:00');
INSERT IGNORE INTO review_assign (id,code,registration_id,competition_id,expert_id,status,avoid_reason,match_score,assign_time,accept_time,submit_time) VALUES (11,'A00011',10,3,3,'已提交',NULL,2,'2026-10-20 10:00:00','2026-12-22 14:00:00','2026-10-25 16:00:00');
INSERT IGNORE INTO review_assign (id,code,registration_id,competition_id,expert_id,status,avoid_reason,match_score,assign_time,accept_time,submit_time) VALUES (12,'A00012',10,3,7,'已提交',NULL,2,'2026-10-20 10:00:00','2026-12-22 14:00:00','2026-10-25 16:00:00');
INSERT IGNORE INTO review_assign (id,code,registration_id,competition_id,expert_id,status,avoid_reason,match_score,assign_time,accept_time,submit_time) VALUES (13,'A00013',11,4,4,'已提交',NULL,2,'2026-10-08 10:00:00','2026-12-22 14:00:00','2026-10-25 16:00:00');
INSERT IGNORE INTO review_assign (id,code,registration_id,competition_id,expert_id,status,avoid_reason,match_score,assign_time,accept_time,submit_time) VALUES (14,'A00014',11,4,5,'已提交',NULL,2,'2026-10-08 10:00:00','2026-12-22 14:00:00','2026-10-25 16:00:00');
INSERT IGNORE INTO review_assign (id,code,registration_id,competition_id,expert_id,status,avoid_reason,match_score,assign_time,accept_time,submit_time) VALUES (15,'A00015',11,4,8,'已提交',NULL,2,'2026-10-08 10:00:00','2026-12-22 14:00:00','2026-10-25 16:00:00');
INSERT IGNORE INTO review_assign (id,code,registration_id,competition_id,expert_id,status,avoid_reason,match_score,assign_time,accept_time,submit_time) VALUES (16,'A00016',12,4,2,'已提交',NULL,2,'2026-10-08 10:00:00','2026-12-22 14:00:00','2026-10-25 16:00:00');
INSERT IGNORE INTO review_assign (id,code,registration_id,competition_id,expert_id,status,avoid_reason,match_score,assign_time,accept_time,submit_time) VALUES (17,'A00017',12,4,3,'已提交',NULL,2,'2026-10-08 10:00:00','2026-12-22 14:00:00','2026-10-25 16:00:00');
INSERT IGNORE INTO review_assign (id,code,registration_id,competition_id,expert_id,status,avoid_reason,match_score,assign_time,accept_time,submit_time) VALUES (18,'A00018',12,4,6,'已提交',NULL,2,'2026-10-08 10:00:00','2026-12-22 14:00:00','2026-10-25 16:00:00');
INSERT IGNORE INTO review_assign (id,code,registration_id,competition_id,expert_id,status,avoid_reason,match_score,assign_time,accept_time,submit_time) VALUES (19,'A00019',13,4,1,'已提交',NULL,2,'2026-10-08 10:00:00','2026-12-22 14:00:00','2026-10-25 16:00:00');
INSERT IGNORE INTO review_assign (id,code,registration_id,competition_id,expert_id,status,avoid_reason,match_score,assign_time,accept_time,submit_time) VALUES (20,'A00020',13,4,3,'已提交',NULL,2,'2026-10-08 10:00:00','2026-12-22 14:00:00','2026-10-25 16:00:00');
INSERT IGNORE INTO review_assign (id,code,registration_id,competition_id,expert_id,status,avoid_reason,match_score,assign_time,accept_time,submit_time) VALUES (21,'A00021',13,4,4,'已提交',NULL,2,'2026-10-08 10:00:00','2026-12-22 14:00:00','2026-10-25 16:00:00');
-- ========== 评分与成绩 ==========
INSERT IGNORE INTO review_score (id,code,assign_id,registration_id,competition_id,expert_id,innovation,commercial,team,social,presentation,total,comment,status,score_time) VALUES (1,'SC00001',4,8,3,1,78.6,77.6,78.2,77.2,78.5,78.04,'作品完成度较高，团队分工合理，答辩表达可以更加精炼。','已提交','2026-10-25 16:00:00');
INSERT IGNORE INTO review_score (id,code,assign_id,registration_id,competition_id,expert_id,innovation,commercial,team,social,presentation,total,comment,status,score_time) VALUES (2,'SC00002',5,8,3,4,80.6,79.6,80.2,79.2,80.5,80.04,'方案具有较好的应用前景，建议明确首批用户与推广路径。','已提交','2026-10-25 16:00:00');
INSERT IGNORE INTO review_score (id,code,assign_id,registration_id,competition_id,expert_id,innovation,commercial,team,social,presentation,total,comment,status,score_time) VALUES (3,'SC00003',6,8,3,6,78.1,77.1,77.7,76.7,78.0,77.54,'模型推导严谨，结论具有一定参考价值，建议补充灵敏度分析。','已提交','2026-10-25 16:00:00');
INSERT IGNORE INTO review_score (id,code,assign_id,registration_id,competition_id,expert_id,innovation,commercial,team,social,presentation,total,comment,status,score_time) VALUES (4,'SC00004',7,9,3,2,87.2,86.2,86.8,85.8,87.1,86.64,'作品创新性较突出，建议加强知识产权保护与数据安全设计。','已提交','2026-10-25 16:00:00');
INSERT IGNORE INTO review_score (id,code,assign_id,registration_id,competition_id,expert_id,innovation,commercial,team,social,presentation,total,comment,status,score_time) VALUES (5,'SC00005',8,9,3,5,85.4,84.4,85.0,84.0,85.3,84.84,'项目选题贴近实际需求，技术路线清晰，建议进一步补充成本测算。','已提交','2026-10-25 16:00:00');
INSERT IGNORE INTO review_score (id,code,assign_id,registration_id,competition_id,expert_id,innovation,commercial,team,social,presentation,total,comment,status,score_time) VALUES (6,'SC00006',9,9,3,8,87.8,86.8,87.4,86.4,87.7,87.24,'作品完成度较高，团队分工合理，答辩表达可以更加精炼。','已提交','2026-10-25 16:00:00');
INSERT IGNORE INTO review_score (id,code,assign_id,registration_id,competition_id,expert_id,innovation,commercial,team,social,presentation,total,comment,status,score_time) VALUES (7,'SC00007',10,10,3,1,70.1,69.1,69.7,68.7,70.0,69.54,'方案具有较好的应用前景，建议明确首批用户与推广路径。','已提交','2026-10-25 16:00:00');
INSERT IGNORE INTO review_score (id,code,assign_id,registration_id,competition_id,expert_id,innovation,commercial,team,social,presentation,total,comment,status,score_time) VALUES (8,'SC00008',11,10,3,3,71.6,70.6,71.2,70.2,71.5,71.04,'模型推导严谨，结论具有一定参考价值，建议补充灵敏度分析。','已提交','2026-10-25 16:00:00');
INSERT IGNORE INTO review_score (id,code,assign_id,registration_id,competition_id,expert_id,innovation,commercial,team,social,presentation,total,comment,status,score_time) VALUES (9,'SC00009',12,10,3,7,69.6,68.6,69.2,68.2,69.5,69.04,'作品创新性较突出，建议加强知识产权保护与数据安全设计。','已提交','2026-10-25 16:00:00');
INSERT IGNORE INTO review_score (id,code,assign_id,registration_id,competition_id,expert_id,innovation,commercial,team,social,presentation,total,comment,status,score_time) VALUES (10,'SC00010',13,11,4,4,83.6,82.6,83.2,82.2,83.5,83.04,'项目选题贴近实际需求，技术路线清晰，建议进一步补充成本测算。','已提交','2026-10-25 16:00:00');
INSERT IGNORE INTO review_score (id,code,assign_id,registration_id,competition_id,expert_id,innovation,commercial,team,social,presentation,total,comment,status,score_time) VALUES (11,'SC00011',14,11,4,5,85.6,84.6,85.2,84.2,85.5,85.04,'作品完成度较高，团队分工合理，答辩表达可以更加精炼。','已提交','2026-10-25 16:00:00');
INSERT IGNORE INTO review_score (id,code,assign_id,registration_id,competition_id,expert_id,innovation,commercial,team,social,presentation,total,comment,status,score_time) VALUES (12,'SC00012',15,11,4,8,84.6,83.6,84.2,83.2,84.5,84.04,'方案具有较好的应用前景，建议明确首批用户与推广路径。','已提交','2026-10-25 16:00:00');
INSERT IGNORE INTO review_score (id,code,assign_id,registration_id,competition_id,expert_id,innovation,commercial,team,social,presentation,total,comment,status,score_time) VALUES (13,'SC00013',16,12,4,2,88.6,87.6,88.2,87.2,88.5,88.04,'模型推导严谨，结论具有一定参考价值，建议补充灵敏度分析。','已提交','2026-10-25 16:00:00');
INSERT IGNORE INTO review_score (id,code,assign_id,registration_id,competition_id,expert_id,innovation,commercial,team,social,presentation,total,comment,status,score_time) VALUES (14,'SC00014',17,12,4,3,90.6,89.6,90.2,89.2,90.5,90.04,'作品创新性较突出，建议加强知识产权保护与数据安全设计。','已提交','2026-10-25 16:00:00');
INSERT IGNORE INTO review_score (id,code,assign_id,registration_id,competition_id,expert_id,innovation,commercial,team,social,presentation,total,comment,status,score_time) VALUES (15,'SC00015',18,12,4,6,89.9,88.9,89.5,88.5,89.8,89.34,'项目选题贴近实际需求，技术路线清晰，建议进一步补充成本测算。','已提交','2026-10-25 16:00:00');
INSERT IGNORE INTO review_score (id,code,assign_id,registration_id,competition_id,expert_id,innovation,commercial,team,social,presentation,total,comment,status,score_time) VALUES (16,'SC00016',19,13,4,1,79.6,78.6,79.2,78.2,79.5,79.04,'作品完成度较高，团队分工合理，答辩表达可以更加精炼。','已提交','2026-10-25 16:00:00');
INSERT IGNORE INTO review_score (id,code,assign_id,registration_id,competition_id,expert_id,innovation,commercial,team,social,presentation,total,comment,status,score_time) VALUES (17,'SC00017',20,13,4,3,81.1,80.1,80.7,79.7,81.0,80.54,'方案具有较好的应用前景，建议明确首批用户与推广路径。','已提交','2026-10-25 16:00:00');
INSERT IGNORE INTO review_score (id,code,assign_id,registration_id,competition_id,expert_id,innovation,commercial,team,social,presentation,total,comment,status,score_time) VALUES (18,'SC00018',21,13,4,4,80.1,79.1,79.7,78.7,80.0,79.54,'模型推导严谨，结论具有一定参考价值，建议补充灵敏度分析。','已提交','2026-10-25 16:00:00');
INSERT IGNORE INTO score_result (id,registration_id,competition_id,track,group_name,group_key,expert_count,min_score,max_score,diff,remove_extreme,final_score,rank_no,group_total,award_level,consistency,calc_time) VALUES (1,8,3,'数学建模','本科组','数学建模 · 本科组',3,77.54,80.04,2.5,0,78.54,2,3,'二等奖','一致','2026-10-26 10:00:00');
INSERT IGNORE INTO score_result (id,registration_id,competition_id,track,group_name,group_key,expert_count,min_score,max_score,diff,remove_extreme,final_score,rank_no,group_total,award_level,consistency,calc_time) VALUES (2,9,3,'数学建模','本科组','数学建模 · 本科组',3,84.84,87.24,2.4,0,86.24,1,3,'一等奖','一致','2026-10-26 10:00:00');
INSERT IGNORE INTO score_result (id,registration_id,competition_id,track,group_name,group_key,expert_count,min_score,max_score,diff,remove_extreme,final_score,rank_no,group_total,award_level,consistency,calc_time) VALUES (3,10,3,'数学建模','本科组','数学建模 · 本科组',3,69.04,71.04,2.0,0,69.87,3,3,'三等奖','一致','2026-10-26 10:00:00');
INSERT IGNORE INTO score_result (id,registration_id,competition_id,track,group_name,group_key,expert_count,min_score,max_score,diff,remove_extreme,final_score,rank_no,group_total,award_level,consistency,calc_time) VALUES (4,11,4,'哲学社会科学类社会调查报告','本科组','哲学社会科学类社会调查报告 · 本科组',3,83.04,85.04,2.0,0,84.04,2,3,'二等奖','一致','2026-10-26 10:00:00');
INSERT IGNORE INTO score_result (id,registration_id,competition_id,track,group_name,group_key,expert_count,min_score,max_score,diff,remove_extreme,final_score,rank_no,group_total,award_level,consistency,calc_time) VALUES (5,12,4,'哲学社会科学类社会调查报告','本科组','哲学社会科学类社会调查报告 · 本科组',3,88.04,90.04,2.0,0,89.14,1,3,'一等奖','一致','2026-10-26 10:00:00');
INSERT IGNORE INTO score_result (id,registration_id,competition_id,track,group_name,group_key,expert_count,min_score,max_score,diff,remove_extreme,final_score,rank_no,group_total,award_level,consistency,calc_time) VALUES (6,13,4,'哲学社会科学类社会调查报告','本科组','哲学社会科学类社会调查报告 · 本科组',3,79.04,80.54,1.5,0,79.71,3,3,'三等奖','一致','2026-10-26 10:00:00');
INSERT IGNORE INTO score_appeal (id,code,registration_id,applicant_id,reason,status,reply,apply_time,handle_time) VALUES (1,'AP00001',10,5,'对现场表达与答辩得分有异议，申请复核评分表各项要素分合计。','已受理','经复核，评分表要素分合计无误，维持原成绩。','2026-10-27 09:00:00','2026-10-28 10:00:00');
INSERT IGNORE INTO score_appeal (id,code,registration_id,applicant_id,reason,status,reply,apply_time,handle_time) VALUES (2,'AP00002',13,6,'申请核对加权总分计算及组内排名。','待处理',NULL,'2026-12-20 15:00:00',NULL);
-- ========== 成果与转化 ==========
INSERT IGNORE INTO achievement (id,code,registration_id,name,type,obtain_date,sign_unit,convertible,status,remark,create_time) VALUES (1,'AC00001',9,'面向应急物资配送的多目标调度软件','软件著作权','2026-10-20','经济与管理学院',1,'已核验','登记号 2026SR0987654','2026-10-21 09:00:00');
INSERT IGNORE INTO achievement (id,code,registration_id,name,type,obtain_date,sign_unit,convertible,status,remark,create_time) VALUES (2,'AC00002',12,'岭南非遗数字影像资料库','软件著作权','2026-10-25','艺术与传媒学院',1,'已核验','已获软件著作权登记受理','2026-10-26 09:00:00');
INSERT IGNORE INTO achievement (id,code,registration_id,name,type,obtain_date,sign_unit,convertible,status,remark,create_time) VALUES (3,'AC00003',8,'城市共享单车潮汐调度预测模型','学术论文','2026-11-05','计算机与人工智能学院',0,'已登记','投稿中','2026-11-06 09:00:00');
INSERT IGNORE INTO achievement (id,code,registration_id,name,type,obtain_date,sign_unit,convertible,status,remark,create_time) VALUES (4,'AC00004',11,'乡村振兴农产品品牌策划方案','产品原型','2026-10-18','计算机与人工智能学院',1,'已登记','已在两个乡镇试点应用','2026-10-19 09:00:00');
INSERT IGNORE INTO achievement (id,code,registration_id,name,type,obtain_date,sign_unit,convertible,status,remark,create_time) VALUES (5,'AC00005',13,'校园环境监测与低碳行为引导调研报告','学术论文','2026-11-12','生物与医药学院',0,'已登记','已提交学术期刊审稿','2026-11-13 09:00:00');
INSERT IGNORE INTO achievement (id,code,registration_id,name,type,obtain_date,sign_unit,convertible,status,remark,create_time) VALUES (6,'AC00006',2,'校园二手图书循环平台V1.0','软件著作权','2026-12-01','经济与管理学院',1,'已登记','待补充用户手册','2026-12-02 09:00:00');
INSERT IGNORE INTO transform_track (id,code,achievement_id,partner,mode,amount,stage,follow_count,last_follow,follower,create_time) VALUES (1,'TF00001',1,'云栖创业投资管理有限公司','技术许可',12.0,'已落地',2,'2026-12-10 10:00:00','创新创业学院成果转化办','2026-11-01 09:00:00');
INSERT IGNORE INTO transform_track (id,code,achievement_id,partner,mode,amount,stage,follow_count,last_follow,follower,create_time) VALUES (2,'TF00002',2,'岭南文化传播有限公司','作价入股',30.0,'洽谈中',1,'2026-12-15 10:00:00','创新创业学院成果转化办','2026-11-08 09:00:00');
INSERT IGNORE INTO transform_track (id,code,achievement_id,partner,mode,amount,stage,follow_count,last_follow,follower,create_time) VALUES (3,'TF00003',6,'青禾文化传播有限公司','技术许可',5.0,'待对接',1,'2026-12-12 10:00:00','创新创业学院成果转化办','2026-11-20 09:00:00');
INSERT IGNORE INTO transform_track (id,code,achievement_id,partner,mode,amount,stage,follow_count,last_follow,follower,create_time) VALUES (4,'TF00004',4,'广州乡约文化传播有限公司','技术咨询',3.0,'未启动',0,NULL,'创新创业学院成果转化办','2026-12-05 09:00:00');
INSERT IGNORE INTO follow_record (id,track_id,content,remark,follower,follow_time) VALUES (1,1,'与对接单位完成技术许可合同签署，约定首期许可费用 12 万元。','合同编号 YQ-2026-018','创新创业学院成果转化办','2026-11-10 10:00:00');
INSERT IGNORE INTO follow_record (id,track_id,content,remark,follower,follow_time) VALUES (2,1,'完成软件系统交付与人员培训，项目正式落地运行。','已完成验收','创新创业学院成果转化办','2026-12-10 10:00:00');
INSERT IGNORE INTO follow_record (id,track_id,content,remark,follower,follow_time) VALUES (3,2,'就作价入股比例与公司治理安排进行第二轮磋商。','待法务审核','创新创业学院成果转化办','2026-12-15 10:00:00');
INSERT IGNORE INTO follow_record (id,track_id,content,remark,follower,follow_time) VALUES (4,3,'向对接单位发送平台技术资料，等待企业反馈合作意向。','已发送资料','创新创业学院成果转化办','2026-12-12 10:00:00');
-- ========== AI 知识库与日志 ==========
INSERT IGNORE INTO ai_knowledge (id,title,category,keywords,content,status,create_time) VALUES (1,'竞赛报名基本规则','报名规则','报名,名额,截止,重复报名,资格','学生登录后可在“竞赛报名”页面查看正在报名的竞赛并在线报名。每位学生同一竞赛只能报名一个项目，报名时需填写项目名称、团队名称、赛道、组别、所属学院、负责人、指导教师、团队人数、联系电话和项目简介。竞赛设置报名名额上限，名额已满后系统自动关闭报名入口。报名时间为竞赛公布的报名开始时间至报名截止时间，逾期不能报名。',1,'2026-12-01 09:00:00');
INSERT IGNORE INTO ai_knowledge (id,title,category,keywords,content,status,create_time) VALUES (2,'参赛材料提交要求','材料要求','材料,商业计划书,PPT,佐证材料,格式,Word,PDF,截止','参赛学生须在竞赛规定的截止提交时间前上传三类材料：1. 商业计划书，仅支持 Word 文档（.doc/.docx）；2. 参赛 PPT，仅支持 PDF 文件（.pdf）；3. 佐证材料，支持 PDF、Word、图片（JPG/PNG）或 ZIP 压缩包。截止时间前可重新上传覆盖旧版本，系统自动记录版本号；到达截止时间后系统禁止上传、修改和删除材料，请务必提前提交。',1,'2026-12-01 09:00:00');
INSERT IGNORE INTO ai_knowledge (id,title,category,keywords,content,status,create_time) VALUES (3,'形式审查与查重规则','评审规则','形式审查,查重,相似度,重复,退回补正','形式审查由管理员对每个报名项目自动执行：检查商业计划书和参赛 PPT 是否缺交，校验项目简介不少于 80 字、团队人数不少于 3 人、项目名称不少于 4 个字等规则；同时以项目简介文本进行查重，采用 3-gram 词片 Jaccard 相似度（权重 60%）与 64 位 SimHash 汉明距离相似度（权重 40%）合成综合相似度。综合相似度不低于 0.85 判定为“高度疑似重复”，不低于 0.70 判定为“需人工复核”，其余为“未发现重复”。审查结论分为通过、退回补正、不通过，同一项目退回补正累计不超过 3 次。',1,'2026-12-01 09:00:00');
INSERT IGNORE INTO ai_knowledge (id,title,category,keywords,content,status,create_time) VALUES (4,'评审专家与评分办法','评审规则','专家,回避,指派,评分,权重,成绩合成,获奖比例','每个参赛项目由 3 名评审专家评审，最多 5 名。专家回避规则：专家不得评审其所属单位与项目所属学院相同的项目，也不得评审本人担任指导教师的项目。评分采用五维加权模板：项目创新性 25%、商业价值与可行性 20%、团队协作与执行力 15%、社会价值与带动就业 20%、现场表达与答辩 20%，各要素按百分制打分后加权得到总分。成绩合成时，若已提交评分的专家不少于 5 人，去掉一个最高分和一个最低分后取均值；3 至 4 人时直接取算术均值。组内专家总分最大分差超过 20 分标记为“需复核”。按赛道与组别分组排名，一等奖约占 10%、二等奖 20%、三等奖 30%。',1,'2026-12-01 09:00:00');
INSERT IGNORE INTO ai_knowledge (id,title,category,keywords,content,status,create_time) VALUES (5,'公假办理说明','公假说明','公假,请假,培训,路演,比赛','报名并按要求提交完整参赛材料的团队成员，在参加竞赛培训、路演及正式比赛期间，按学校教学管理规定办理公假。公假单由竞赛主办单位或创新创业学院统一出具，带队教师负责汇总名单并提交。公假期间不影响课程考勤，任课教师不得因此扣减学生平时成绩。具体公假安排以各竞赛通知为准。',1,'2026-12-01 09:00:00');
INSERT IGNORE INTO ai_knowledge (id,title,category,keywords,content,status,create_time) VALUES (6,'系统使用与账号说明','系统使用','登录,账号,密码,个人中心,成长历程,资料提取','系统分为管理员和学生两类角色。管理员负责竞赛发布、报名管理、材料审核与资料提取、形式审查与查重、专家指派、评审打分与成绩合成、成果转化和统计报表；学生可以浏览竞赛、在线报名、上传参赛材料、查看审核结果、维护个人信息并查看个人成长历程。默认管理员账号为 admin，学生演示账号为 student01 至 student08，初始口令均为 Aa!123，首次登录后请及时在个人中心修改密码。',1,'2026-12-01 09:00:00');
INSERT IGNORE INTO operation_log (id,user_id,username,action,detail,create_time) VALUES (1,1,'admin','发布竞赛','发布竞赛「2026年大学生创新创业大赛校内选拔赛」','2026-11-20 10:00:00');
INSERT IGNORE INTO operation_log (id,user_id,username,action,detail,create_time) VALUES (2,1,'admin','发布竞赛','发布竞赛「2026年广东省大学生计算机设计大赛校内选拔赛」','2026-12-10 09:00:00');
INSERT IGNORE INTO operation_log (id,user_id,username,action,detail,create_time) VALUES (3,2,'student01','提交报名','报名「智巡田畴——面向丘陵山地的多光谱农田巡检无人机系统」','2026-12-15 10:30:00');
INSERT IGNORE INTO operation_log (id,user_id,username,action,detail,create_time) VALUES (4,5,'student04','上材料','上传商业计划书（智巡田畴）','2026-12-19 10:00:00');
INSERT IGNORE INTO operation_log (id,user_id,username,action,detail,create_time) VALUES (5,1,'admin','形式审查','对项目「声途科技」出具退回补正结论','2026-12-20 11:05:00');
INSERT IGNORE INTO operation_log (id,user_id,username,action,detail,create_time) VALUES (6,1,'admin','成绩合成','完成 2026 年大学生创新创业大赛校内选拔赛成绩合成','2026-10-26 10:00:00');
INSERT IGNORE INTO operation_log (id,user_id,username,action,detail,create_time) VALUES (7,1,'admin','评审指派','为项目「校园二手图书循环交易平台」指派 3 位评审专家','2026-12-22 10:00:00');
INSERT IGNORE INTO operation_log (id,user_id,username,action,detail,create_time) VALUES (8,1,'admin','成果登记','登记成果「面向应急物资配送的多目标调度软件」','2026-10-21 09:00:00');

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
