# ------------------------------------------------
# --- SCRIPT DE MIGRAÇÃO PARA ÚLTIMA VERSÃO GC ---
# ------------------------------------------------

# -----------------------------------------------------
# --- Alteração inicial MV + cancelamento de pagers ---
# -----------------------------------------------------
CREATE TABLE `mv_events` (
  `id_mv_event` int(11) NOT NULL,
  `mv_event` varchar(45) DEFAULT NULL,
  PRIMARY KEY (`id_mv_event`),
  UNIQUE KEY `mv_event_UNIQUE` (`mv_event`)
) ENGINE=InnoDB DEFAULT CHARSET=latin1;
INSERT INTO mv_events (id_mv_event, mv_event) VALUES (1,'Alta médica'),(2,'Alta hospitalar');
ALTER TABLE `event_types` 
ADD COLUMN `id_mv_event` INT NULL AFTER `extension`,
ADD UNIQUE INDEX `id_mv_event_UNIQUE` (`id_mv_event` ASC);
ALTER TABLE `event_types` 
ADD CONSTRAINT `fk_event_types_1`
  FOREIGN KEY (`id_mv_event`)
  REFERENCES `mv_events` (`id_mv_event`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;
ALTER TABLE `beds` 
ADD COLUMN `id_mv_bed` INT NULL AFTER `extension`,
ADD UNIQUE INDEX `id_mv_bed_UNIQUE` (`id_mv_bed` ASC);

drop view view_beds;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_beds` AS select `c`.`id_wing` AS `id_wing`,`c`.`wing` AS `wing`,`a`.`id_room` AS `id_room`,`b`.`room` AS `room`,`a`.`id_bed` AS `id_bed`,`a`.`bed` AS `bed`,`c`.`r4` AS `r4_wing`,`b`.`r4` AS `r4_room`,`a`.`r4` AS `r4`,`a`.`id_mv_bed` AS `id_mv_bed`,`a`.`extension` AS `extension`,(select group_concat(concat(`e`.`event_type`,':',`r`.`tap_rule`) order by `e`.`event_type` ASC separator ',') from ((`bed_tap_actions` `x` left join `event_types` `e` on((`e`.`id_event_type` = `x`.`id_event_type`))) left join `tap_rules` `r` on((`r`.`id_tap_rule` = `x`.`id_tap_rule`))) where (`x`.`id_bed` = `a`.`id_bed`) group by `x`.`id_bed`) AS `tap_actions`,(select group_concat(concat(`e`.`event_type`,':',`m`.`msf_rrt_setup`) order by `e`.`event_type` ASC separator ',') from ((`bed_msf_actions` `x` left join `event_types` `e` on((`e`.`id_event_type` = `x`.`id_event_type`))) left join `msf_rrt_setup` `m` on((`m`.`id_msf_rrt_setup` = `x`.`id_msf_rrt_setup`))) where (`x`.`id_bed` = `a`.`id_bed`) group by `x`.`id_bed`) AS `msf_actions` from ((`beds` `a` join `rooms` `b` on((`a`.`id_room` = `b`.`id_room`))) join `wings` `c` on((`b`.`id_wing` = `c`.`id_wing`)));

ALTER TABLE `tap_rules` 
ADD COLUMN `format_cancel` VARCHAR(255) NOT NULL DEFAULT '' AFTER `format`;

CREATE TABLE `tap_cancel_pagers` (
  `id_tap_cancel_pager` INT NOT NULL AUTO_INCREMENT,
  `id_tap_rule` INT NOT NULL,
  `id_pager` INT NOT NULL,
  PRIMARY KEY (`id_tap_cancel_pager`),
  INDEX `fk_tap_cancel_pagers_1_idx` (`id_tap_rule` ASC),
  INDEX `fk_tap_cancel_pagers_2_idx` (`id_pager` ASC),
  UNIQUE INDEX `UNIQUE` (`id_tap_rule` ASC, `id_pager` ASC),
  CONSTRAINT `fk_tap_cancel_pagers_1`
    FOREIGN KEY (`id_tap_rule`)
    REFERENCES `tap_rules` (`id_tap_rule`)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
  CONSTRAINT `fk_tap_cancel_pagers_2`
    FOREIGN KEY (`id_pager`)
    REFERENCES `pagers` (`id_pager`)
    ON DELETE CASCADE
    ON UPDATE CASCADE);
    
drop view view_tap_rules;    
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_tap_rules` AS select `a`.`id_tap_rule` AS `id_tap_rule`,`a`.`tap_rule` AS `tap_rule`,`a`.`format` AS `format`,`a`.`format_cancel` AS `format_cancel`,group_concat(concat('[',`b`.`offset`,'s: ',`b`.`pagers`,']') order by `b`.`id_tap_step` ASC separator ',') AS `steps` from (`tap_rules` `a` join `view_tap_steps` `b` on((`a`.`id_tap_rule` = `b`.`id_tap_rule`))) group by `a`.`id_tap_rule`;

CREATE TABLE `event_categories` (
  `id_event_category` INT NOT NULL AUTO_INCREMENT,
  `event_category` VARCHAR(64) NULL,
  PRIMARY KEY (`id_event_category`),
  UNIQUE INDEX `event_category_UNIQUE` (`event_category` ASC));

INSERT INTO event_categories (event_category) VALUES ('Códigos'), ('Hotelaria');

ALTER TABLE `event_types` 
ADD COLUMN `id_event_category` INT NOT NULL DEFAULT 1 AFTER `id_mv_event`,
ADD INDEX `fk_event_types_2_idx` (`id_event_category` ASC);
  
ALTER TABLE `event_types` 
ADD CONSTRAINT `fk_event_types_2`
 FOREIGN KEY (`id_event_category`)
 REFERENCES `event_categories` (`id_event_category`)
 ON DELETE RESTRICT
 ON UPDATE CASCADE;

ALTER TABLE `event_types` 
DROP FOREIGN KEY `fk_event_types_2`;
ALTER TABLE `event_types` 
CHANGE COLUMN `id_event_category` `id_event_category` INT(11) NOT NULL ;
ALTER TABLE `event_types` 
ADD CONSTRAINT `fk_event_types_2`
  FOREIGN KEY (`id_event_category`)
  REFERENCES `event_categories` (`id_event_category`)
  ON UPDATE CASCADE;

# ------------------------------------------------------------------------
# --- MV (bidirecional) + msg simples de notificação Spectralink ---
# ------------------------------------------------------------------------
INSERT INTO `mv_events` (`id_mv_event`, `mv_event`) VALUES ('3', 'Pós-limpeza');
INSERT INTO `mv_events` (`id_mv_event`, `mv_event`) VALUES ('4', 'Manutenção');

ALTER TABLE `msf_rrt_setup` 
ADD COLUMN `single_mode` BIT NOT NULL AFTER `msf_rrt_setup`;

ALTER TABLE `msf_rrt_setup` 
CHANGE COLUMN `format` `format` VARCHAR(45) NOT NULL AFTER `single_mode`,
CHANGE COLUMN `id_broadcast_group` `id_broadcast_group` INT(11) NOT NULL AFTER `format`,
CHANGE COLUMN `rrt_cancel` `rrt_cancel` BIT(1) NULL ,
CHANGE COLUMN `min_members` `min_members` INT(11) NULL ,
CHANGE COLUMN `min_finish` `min_finish` INT(11) NULL ;

drop view view_events;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_events` AS select `a`.`id_event` AS `id_event`,`e`.`event_category` AS `event_category`,`e`.`id_event_category` AS `id_event_category`,`a`.`id_event_type` AS `id_event_type`,`a`.`id_bed` AS `id_bed`,`a`.`t0` AS `t0`,`a`.`t1` AS `t1`,`a`.`t2` AS `t2`,`a`.`cancel_user` AS `cancel_user`,`a`.`cancel_reason` AS `cancel_reason`,`a`.`source` AS `source`,`b`.`event_type` AS `event_type`,(select `msf_log`.`id_msf` from `msf_log` where (`msf_log`.`id_event` = `a`.`id_event`) limit 1) AS `id_msf`,`d`.`id_wing` AS `id_wing`,`d`.`wing` AS `wing`,`d`.`id_room` AS `id_room`,`d`.`room` AS `room`,`d`.`bed` AS `bed`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`a`.`t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t1_date`,date_format(from_unixtime((`a`.`t2` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t2_date`,`a`.`response_time` AS `response_time`,`a`.`activity_time` AS `activity_time`,`a`.`total_time` AS `total_time`,concat('',sec_to_time(`a`.`response_time`)) AS `response`,concat('',sec_to_time(`a`.`activity_time`)) AS `activity`,concat('',sec_to_time(`a`.`total_time`)) AS `total`,group_concat(`c`.`result` order by `c`.`result` ASC separator ',') AS `attendances` from ((((`events` `a` join `event_types` `b` on((`a`.`id_event_type` = `b`.`id_event_type`))) left join `view_msf_log` `c` on((`a`.`id_event` = `c`.`id_event`))) join `view_beds` `d` on((`a`.`id_bed` = `d`.`id_bed`))) join `event_categories` `e` on((`b`.`id_event_category` = `e`.`id_event_category`))) group by `a`.`id_event`;
drop view view_msf_log;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_msf_log` AS select `a`.`id_msf_log` AS `id_msf_log`,`a`.`id_event` AS `id_event`,`a`.`id_msf` AS `id_msf`,`a`.`id_handset` AS `id_handset`,`a`.`id_msf_state` AS `id_msf_state`,`a`.`s0_t0` AS `s0_t0`,`a`.`s0_t1` AS `s0_t1`,`a`.`s1_t0` AS `s1_t0`,`a`.`s1_t1` AS `s1_t1`,`a`.`s2_t0` AS `s2_t0`,`a`.`s2_t1` AS `s2_t1`,(((`a`.`s0_t1` - `b`.`t0`) / 1000) DIV 1) AS `s0_elapsed`,(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000) DIV 1) AS `s1_elapsed`,(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000) DIV 1) AS `s2_elapsed`,sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) AS `s0_elapsed_fmt`,sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) AS `s1_elapsed_fmt`,sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) AS `s2_elapsed_fmt`,date_format(from_unixtime((`a`.`s0_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s0_date`,date_format(from_unixtime((`a`.`s1_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s1_date`,date_format(from_unixtime((`a`.`s2_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s2_date`,`b`.`t0` AS `t0`,date_format(from_unixtime((`b`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,`g`.`id_event_category` AS `id_event_category`,`g`.`event_category` AS `event_category`,`c`.`id_event_type` AS `id_event_type`,`c`.`event_type` AS `event_type`,`d`.`id_wing` AS `id_wing`,`d`.`wing` AS `wing`,`d`.`room` AS `room`,`d`.`bed` AS `bed`,`e`.`msf_state` AS `msf_state`,`f`.`handset` AS `handset`,`f`.`address` AS `address`,concat(`f`.`handset`,' [',`e`.`msf_state`,' ',convert((case when (`a`.`id_msf_state` = 1) then sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) when (`a`.`id_msf_state` = 2) then sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) when (`a`.`id_msf_state` = 3) then sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) else '' end) using latin1),']') AS `result` from ((((((`msf_log` `a` join `events` `b` on((`a`.`id_event` = `b`.`id_event`))) join `event_types` `c` on((`b`.`id_event_type` = `c`.`id_event_type`))) join `view_beds` `d` on((`b`.`id_bed` = `d`.`id_bed`))) join `msf_states` `e` on((`a`.`id_msf_state` = `e`.`id_msf_state`))) join `handsets` `f` on((`a`.`id_handset` = `f`.`id_handset`))) join `event_categories` `g` on((`c`.`id_event_category` = `g`.`id_event_category`)));
drop view view_tap_log;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_tap_log` AS select `a`.`id_tap_log` AS `id_tap_log`,`a`.`id_event` AS `id_event`,`a`.`message` AS `message`,`a`.`address` AS `address`,`a`.`start_time` AS `start_time`,`a`.`end_time` AS `end_time`,`a`.`response` AS `response`,`a`.`ttl` AS `ttl`,date_format(from_unixtime((`a`.`start_time` / 1000)),'%d/%m/%Y %H:%i:%s') AS `start_date`,date_format(from_unixtime((`a`.`end_time` / 1000)),'%d/%m/%Y %H:%i:%s') AS `end_date`,(((`a`.`end_time` - `a`.`start_time`) / 1000) DIV 1) AS `total_time`,sec_to_time(floor(((`a`.`end_time` - `a`.`start_time`) / 1000))) AS `total`,`e`.`id_event_category` AS `id_event_category`,`e`.`event_category` AS `event_category`,`c`.`id_event_type` AS `id_event_type`,`c`.`event_type` AS `event_type`,`d`.`id_wing` AS `id_wing`,`d`.`wing` AS `wing`,`d`.`room` AS `room`,`d`.`bed` AS `bed` from ((((`tap_log` `a` join `events` `b` on((`a`.`id_event` = `b`.`id_event`))) join `event_types` `c` on((`b`.`id_event_type` = `c`.`id_event_type`))) join `view_beds` `d` on((`b`.`id_bed` = `d`.`id_bed`))) join `event_categories` `e` on((`c`.`id_event_category` = `e`.`id_event_category`)));

CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_event_categories` AS select `a`.`id_event_category` AS `id_event_category`,`a`.`event_category` AS `event_category`,`b`.`id_event_type` AS `id_event_type`,`b`.`event_type` AS `event_type` from (`event_categories` `a` left join `event_types` `b` on((`a`.`id_event_category` = `b`.`id_event_category`))) where (`b`.`id_event_type` <> 0) order by `a`.`event_category`,`b`.`event_type`;

ALTER TABLE `event_types` 
DROP INDEX `color_UNIQUE` ;

CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_tap_cancel_pagers` AS select `a`.`id_tap_rule` AS `id_tap_rule`,group_concat(concat(`b`.`pager`,' (',`b`.`username`,')') order by `b`.`pager` ASC separator ',') AS `cancel_pagers` from (`tap_cancel_pagers` `a` join `pagers` `b` on((`a`.`id_pager` = `b`.`id_pager`))) group by `a`.`id_tap_rule`;
drop view view_tap_rules;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_tap_rules` AS select `a`.`id_tap_rule` AS `id_tap_rule`,`a`.`tap_rule` AS `tap_rule`,`a`.`format` AS `format`,`a`.`format_cancel` AS `format_cancel`,group_concat(concat('[',`b`.`offset`,'s: ',`b`.`pagers`,']') order by `b`.`id_tap_step` ASC separator ',') AS `steps`,`c`.`cancel_pagers` AS `cancel_pagers` from ((`tap_rules` `a` join `view_tap_steps` `b` on((`a`.`id_tap_rule` = `b`.`id_tap_rule`))) left join `view_tap_cancel_pagers` `c` on((`a`.`id_tap_rule` = `c`.`id_tap_rule`))) group by `a`.`id_tap_rule`;

INSERT INTO `alarm_types` (`id_alarm_type`, `alarm_type`) VALUES ('13', 'Integração MV');

CREATE TABLE `user_event_categories` (
  `id_user_category` INT NOT NULL AUTO_INCREMENT,
  `id_user` INT NOT NULL,
  `id_event_category` INT NOT NULL,
  PRIMARY KEY (`id_user_category`),
  INDEX `fk_user_event_categories_1_idx` (`id_user` ASC),
  INDEX `fk_user_event_categories_2_idx` (`id_event_category` ASC),
  UNIQUE INDEX `UNIQUE` (`id_user` ASC, `id_event_category` ASC),
  CONSTRAINT `fk_user_event_categories_1`
    FOREIGN KEY (`id_user`)
    REFERENCES `users` (`id_user`)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
  CONSTRAINT `fk_user_event_categories_2`
    FOREIGN KEY (`id_event_category`)
    REFERENCES `event_categories` (`id_event_category`)
    ON DELETE CASCADE
    ON UPDATE CASCADE);

drop view view_users;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_users` AS select `a`.`id_user` AS `id_user`,`a`.`id_user_rights` AS `id_user_rights`,`a`.`login` AS `login`,`a`.`md5_pwd` AS `md5_pwd`,`a`.`name` AS `name`,`b`.`user_rights` AS `user_rights`,group_concat(`d`.`event_category` order by `d`.`event_category` ASC separator ',') AS `event_categories`,group_concat(`d`.`id_event_category` order by `d`.`id_event_category` ASC separator ',') AS `id_event_categories` from (((`users` `a` join `user_rights` `b` on((`a`.`id_user_rights` = `b`.`id_user_rights`))) left join `user_event_categories` `c` on((`a`.`id_user` = `c`.`id_user`))) left join `event_categories` `d` on((`c`.`id_event_category` = `d`.`id_event_category`))) group by `a`.`id_user`;

# -------------------------------------------
# --- HL7 + alta administrativa CHN (???) ---
# -------------------------------------------
ALTER TABLE `event_types` 
ADD COLUMN `hl7` VARCHAR(128) NULL AFTER `id_mv_event`;
ALTER TABLE `event_types` 
ADD UNIQUE INDEX `hl7_UNIQUE` (`hl7` ASC);

ALTER TABLE `beds` 
ADD COLUMN `hl7` VARCHAR(45) NULL AFTER `id_mv_bed`,
ADD UNIQUE INDEX `hl7_UNIQUE` (`hl7` ASC);

drop view view_beds;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_beds` AS select `c`.`id_wing` AS `id_wing`,`c`.`wing` AS `wing`,`a`.`id_room` AS `id_room`,`b`.`room` AS `room`,`a`.`id_bed` AS `id_bed`,`a`.`bed` AS `bed`,`c`.`r4` AS `r4_wing`,`b`.`r4` AS `r4_room`,`a`.`r4` AS `r4`,`a`.`id_mv_bed` AS `id_mv_bed`,`a`.`extension` AS `extension`,`a`.`hl7` AS `hl7`,(select group_concat(concat(`e`.`event_type`,':',`r`.`tap_rule`) order by `e`.`event_type` ASC separator ',') from ((`bed_tap_actions` `x` left join `event_types` `e` on((`e`.`id_event_type` = `x`.`id_event_type`))) left join `tap_rules` `r` on((`r`.`id_tap_rule` = `x`.`id_tap_rule`))) where (`x`.`id_bed` = `a`.`id_bed`) group by `x`.`id_bed`) AS `tap_actions`,(select group_concat(concat(`e`.`event_type`,':',`m`.`msf_rrt_setup`) order by `e`.`event_type` ASC separator ',') from ((`bed_msf_actions` `x` left join `event_types` `e` on((`e`.`id_event_type` = `x`.`id_event_type`))) left join `msf_rrt_setup` `m` on((`m`.`id_msf_rrt_setup` = `x`.`id_msf_rrt_setup`))) where (`x`.`id_bed` = `a`.`id_bed`) group by `x`.`id_bed`) AS `msf_actions` from ((`beds` `a` join `rooms` `b` on((`a`.`id_room` = `b`.`id_room`))) join `wings` `c` on((`b`.`id_wing` = `c`.`id_wing`)));

INSERT INTO `mv_events` (`id_mv_event`, `mv_event`) VALUES ('5', 'Alta administrativa');

# --------------------------
# --- Timeout de eventos ---
# --------------------------
ALTER TABLE `event_types` 
ADD COLUMN `timeout` INT NULL AFTER `id_event_category`;

# ----------------------------------------------------
# --- Adicionar Unidade a estrutura de leitos ---
# ----------------------------------------------------
CREATE TABLE `buildings` (
  `id_building` int(11) NOT NULL AUTO_INCREMENT,
  `building` varchar(100) NOT NULL,
  PRIMARY KEY (`id_building`),
  UNIQUE KEY `building_UNIQUE` (`building`)
) ENGINE=InnoDB DEFAULT CHARSET=latin1;

INSERT INTO buildings (building) VALUES ('Padrão');

ALTER TABLE `wings` 
ADD COLUMN `id_building` INT NULL AFTER `r4`;

UPDATE wings SET id_building=1;

ALTER TABLE `wings` 
CHANGE COLUMN `id_building` `id_building` INT(11) NOT NULL ;

ALTER TABLE `wings` 
ADD CONSTRAINT `fk_wings_1`
  FOREIGN KEY (`id_building`)
  REFERENCES `buildings` (`id_building`)
  ON DELETE CASCADE
  ON UPDATE CASCADE;

drop view view_wings;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_wings` AS select `a`.`id_wing` AS `id_wing`,`a`.`wing` AS `wing`,`a`.`r4` AS `r4`,`a`.`id_building` AS `id_building`,`b`.`building` AS `building`,count(`d`.`id_bed`) AS `beds_count`,count(distinct `c`.`id_room`) AS `rooms_count` from (((`wings` `a` join `buildings` `b` on((`a`.`id_building` = `b`.`id_building`))) left join `rooms` `c` on((`a`.`id_wing` = `c`.`id_wing`))) left join `beds` `d` on((`c`.`id_room` = `d`.`id_room`))) group by `a`.`id_wing`;
drop view view_beds;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_beds` AS select `c`.`id_building` AS `id_building`,`c`.`building` AS `building`,`c`.`id_wing` AS `id_wing`,`c`.`wing` AS `wing`,`a`.`id_room` AS `id_room`,`b`.`room` AS `room`,`a`.`id_bed` AS `id_bed`,`a`.`bed` AS `bed`,`c`.`r4` AS `r4_wing`,`b`.`r4` AS `r4_room`,`a`.`r4` AS `r4`,`a`.`id_mv_bed` AS `id_mv_bed`,`a`.`extension` AS `extension`,`a`.`hl7` AS `hl7`,(select group_concat(concat(`e`.`event_type`,':',`r`.`tap_rule`) order by `e`.`event_type` ASC separator ',') from ((`bed_tap_actions` `x` left join `event_types` `e` on((`e`.`id_event_type` = `x`.`id_event_type`))) left join `tap_rules` `r` on((`r`.`id_tap_rule` = `x`.`id_tap_rule`))) where (`x`.`id_bed` = `a`.`id_bed`) group by `x`.`id_bed`) AS `tap_actions`,(select group_concat(concat(`e`.`event_type`,':',`m`.`msf_rrt_setup`) order by `e`.`event_type` ASC separator ',') from ((`bed_msf_actions` `x` left join `event_types` `e` on((`e`.`id_event_type` = `x`.`id_event_type`))) left join `msf_rrt_setup` `m` on((`m`.`id_msf_rrt_setup` = `x`.`id_msf_rrt_setup`))) where (`x`.`id_bed` = `a`.`id_bed`) group by `x`.`id_bed`) AS `msf_actions` from ((`beds` `a` join `rooms` `b` on((`a`.`id_room` = `b`.`id_room`))) join `view_wings` `c` on((`b`.`id_wing` = `c`.`id_wing`)));
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_buildings` AS select `a`.`id_building` AS `id_building`,`a`.`building` AS `building`,count(`b`.`id_wing`) AS `wings_count`,sum(`b`.`rooms_count`) AS `rooms_count`,sum(`b`.`beds_count`) AS `beds_count` from (`buildings` `a` left join `view_wings` `b` on((`a`.`id_building` = `b`.`id_building`))) group by `a`.`id_building`;
drop view view_events;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_events` AS select `a`.`id_event` AS `id_event`,`e`.`event_category` AS `event_category`,`e`.`id_event_category` AS `id_event_category`,`a`.`id_event_type` AS `id_event_type`,`a`.`id_bed` AS `id_bed`,`a`.`t0` AS `t0`,`a`.`t1` AS `t1`,`a`.`t2` AS `t2`,`a`.`cancel_user` AS `cancel_user`,`a`.`cancel_reason` AS `cancel_reason`,`a`.`source` AS `source`,`b`.`event_type` AS `event_type`,(select `msf_log`.`id_msf` from `msf_log` where (`msf_log`.`id_event` = `a`.`id_event`) limit 1) AS `id_msf`,`d`.`id_building` AS `id_building`,`d`.`building` AS `building`,`d`.`id_wing` AS `id_wing`,`d`.`wing` AS `wing`,`d`.`id_room` AS `id_room`,`d`.`room` AS `room`,`d`.`bed` AS `bed`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`a`.`t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t1_date`,date_format(from_unixtime((`a`.`t2` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t2_date`,`a`.`response_time` AS `response_time`,`a`.`activity_time` AS `activity_time`,`a`.`total_time` AS `total_time`,concat('',sec_to_time(`a`.`response_time`)) AS `response`,concat('',sec_to_time(`a`.`activity_time`)) AS `activity`,concat('',sec_to_time(`a`.`total_time`)) AS `total`,group_concat(`c`.`result` order by `c`.`result` ASC separator ',') AS `attendances` from ((((`events` `a` join `event_types` `b` on((`a`.`id_event_type` = `b`.`id_event_type`))) left join `view_msf_log` `c` on((`a`.`id_event` = `c`.`id_event`))) join `view_beds` `d` on((`a`.`id_bed` = `d`.`id_bed`))) join `event_categories` `e` on((`b`.`id_event_category` = `e`.`id_event_category`))) group by `a`.`id_event`;
drop view view_msf_log;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_msf_log` AS select `a`.`id_msf_log` AS `id_msf_log`,`a`.`id_event` AS `id_event`,`a`.`id_msf` AS `id_msf`,`a`.`id_handset` AS `id_handset`,`a`.`id_msf_state` AS `id_msf_state`,`a`.`s0_t0` AS `s0_t0`,`a`.`s0_t1` AS `s0_t1`,`a`.`s1_t0` AS `s1_t0`,`a`.`s1_t1` AS `s1_t1`,`a`.`s2_t0` AS `s2_t0`,`a`.`s2_t1` AS `s2_t1`,(((`a`.`s0_t1` - `b`.`t0`) / 1000) DIV 1) AS `s0_elapsed`,(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000) DIV 1) AS `s1_elapsed`,(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000) DIV 1) AS `s2_elapsed`,sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) AS `s0_elapsed_fmt`,sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) AS `s1_elapsed_fmt`,sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) AS `s2_elapsed_fmt`,date_format(from_unixtime((`a`.`s0_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s0_date`,date_format(from_unixtime((`a`.`s1_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s1_date`,date_format(from_unixtime((`a`.`s2_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s2_date`,`b`.`t0` AS `t0`,date_format(from_unixtime((`b`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,`g`.`id_event_category` AS `id_event_category`,`g`.`event_category` AS `event_category`,`c`.`id_event_type` AS `id_event_type`,`c`.`event_type` AS `event_type`,`d`.`id_building` AS `id_building`,`d`.`building` AS `building`,`d`.`id_wing` AS `id_wing`,`d`.`wing` AS `wing`,`d`.`room` AS `room`,`d`.`bed` AS `bed`,`e`.`msf_state` AS `msf_state`,`f`.`handset` AS `handset`,`f`.`address` AS `address`,concat(`f`.`handset`,' [',`e`.`msf_state`,' ',convert((case when (`a`.`id_msf_state` = 1) then sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) when (`a`.`id_msf_state` = 2) then sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) when (`a`.`id_msf_state` = 3) then sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) else '' end) using latin1),']') AS `result` from ((((((`msf_log` `a` join `events` `b` on((`a`.`id_event` = `b`.`id_event`))) join `event_types` `c` on((`b`.`id_event_type` = `c`.`id_event_type`))) join `view_beds` `d` on((`b`.`id_bed` = `d`.`id_bed`))) join `msf_states` `e` on((`a`.`id_msf_state` = `e`.`id_msf_state`))) join `handsets` `f` on((`a`.`id_handset` = `f`.`id_handset`))) join `event_categories` `g` on((`c`.`id_event_category` = `g`.`id_event_category`)));
drop view view_tap_log;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_tap_log` AS select `a`.`id_tap_log` AS `id_tap_log`,`a`.`id_event` AS `id_event`,`a`.`message` AS `message`,`a`.`address` AS `address`,`a`.`start_time` AS `start_time`,`a`.`end_time` AS `end_time`,`a`.`response` AS `response`,`a`.`ttl` AS `ttl`,date_format(from_unixtime((`a`.`start_time` / 1000)),'%d/%m/%Y %H:%i:%s') AS `start_date`,date_format(from_unixtime((`a`.`end_time` / 1000)),'%d/%m/%Y %H:%i:%s') AS `end_date`,(((`a`.`end_time` - `a`.`start_time`) / 1000) DIV 1) AS `total_time`,sec_to_time(floor(((`a`.`end_time` - `a`.`start_time`) / 1000))) AS `total`,`e`.`id_event_category` AS `id_event_category`,`e`.`event_category` AS `event_category`,`c`.`id_event_type` AS `id_event_type`,`c`.`event_type` AS `event_type`,`d`.`id_building` AS `id_building`,`d`.`building` AS `building`,`d`.`id_wing` AS `id_wing`,`d`.`wing` AS `wing`,`d`.`room` AS `room`,`d`.`bed` AS `bed` from ((((`tap_log` `a` join `events` `b` on((`a`.`id_event` = `b`.`id_event`))) join `event_types` `c` on((`b`.`id_event_type` = `c`.`id_event_type`))) join `view_beds` `d` on((`b`.`id_bed` = `d`.`id_bed`))) join `event_categories` `e` on((`c`.`id_event_category` = `e`.`id_event_category`)));

# -------------------------------------------------------------------------
# --- Geração de evento via WEB, registrar origem / dados em T0/T1 e T2 ---
# -------------------------------------------------------------------------
CREATE TABLE `event_sources` (
  `id_event_source` INT NOT NULL AUTO_INCREMENT,
  `event_source` VARCHAR(45) NOT NULL,
  UNIQUE INDEX `event_source_UNIQUE` (`event_source` ASC),
  PRIMARY KEY (`id_event_source`));

INSERT INTO `event_sources` (`event_source`) VALUES ('Sistema');
INSERT INTO `event_sources` (`event_source`) VALUES ('Rauland');
INSERT INTO `event_sources` (`event_source`) VALUES ('API');
INSERT INTO `event_sources` (`event_source`) VALUES ('MV');
INSERT INTO `event_sources` (`event_source`) VALUES ('WEB');
INSERT INTO `event_sources` (`event_source`) VALUES ('HL7');
INSERT INTO `event_sources` (`event_source`) VALUES ('SL');
UPDATE event_sources SET id_event_source=id_event_source - 1;

ALTER TABLE `events` 
ADD COLUMN `t0_event_source` INT NULL AFTER `t0`,
CHANGE COLUMN `source` `t0_event_data` VARCHAR(45) NOT NULL AFTER `t0_event_source`,
ADD COLUMN `t1_event_source` INT NULL AFTER `t1`,
ADD COLUMN `t1_event_data` VARCHAR(45) NULL AFTER `t1_event_source`,
ADD COLUMN `t2_event_source` INT NULL AFTER `t2`,
CHANGE COLUMN `cancel_user` `t2_event_data` VARCHAR(45) NULL AFTER `t2_event_source`,
ADD INDEX `fk_events_t0_event_source_idx` (`t0_event_source` ASC),
ADD INDEX `fk_events_t1_event_source_idx` (`t1_event_source` ASC),
ADD INDEX `fk_events_t2_event_source_idx` (`t2_event_source` ASC),
DROP INDEX INDEX_source,
DROP INDEX INDEX_cancel_user,
ADD INDEX INDEX_t0_event_data (t0_event_data ASC),
ADD INDEX INDEX_t1_event_data (t1_event_data ASC),
ADD INDEX INDEX_t2_event_data (t2_event_data ASC);

UPDATE events SET t0_event_source=
CASE t0_event_data 
WHEN 'Rauland' THEN 1
WHEN 'URA' THEN 2
WHEN 'MV' THEN 3
WHEN 'HL7' THEN 5
ELSE 4 END,
t2_event_source=IF(ISNULL(cancel_reason), NULL, IF(cancel_reason='TIMEOUT', 0, 4));

ALTER TABLE `events` 
CHANGE COLUMN `t0_event_source` `t0_event_source` INT(11) NOT NULL ;

ALTER TABLE `events` 
ADD CONSTRAINT `fk_events_t0_event_source`
  FOREIGN KEY (`t0_event_source`)
  REFERENCES `event_sources` (`id_event_source`)
  ON DELETE CASCADE
  ON UPDATE CASCADE,
ADD CONSTRAINT `fk_events_t1_event_source`
  FOREIGN KEY (`t1_event_source`)
  REFERENCES `event_sources` (`id_event_source`)
  ON DELETE CASCADE
  ON UPDATE CASCADE,
ADD CONSTRAINT `fk_events_t2_event_source`
  FOREIGN KEY (`t2_event_source`)
  REFERENCES `event_sources` (`id_event_source`)
  ON DELETE CASCADE
  ON UPDATE CASCADE;

drop view view_events;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_events` AS select `a`.`id_event` AS `id_event`,`e`.`event_category` AS `event_category`,`e`.`id_event_category` AS `id_event_category`,`a`.`id_event_type` AS `id_event_type`,`a`.`id_bed` AS `id_bed`,`a`.`t0` AS `t0`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t0_event_source` = `event_sources`.`id_event_source`)) AS `t0_event_source`,`a`.`t0_event_source` AS `id_t0_event_source`,`a`.`t0_event_data` AS `t0_event_data`,`a`.`t1` AS `t1`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t1_event_source` = `event_sources`.`id_event_source`)) AS `t1_event_source`,`a`.`t1_event_source` AS `id_t1_event_source`,`a`.`t1_event_data` AS `t1_event_data`,`a`.`t2` AS `t2`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t2_event_source` = `event_sources`.`id_event_source`)) AS `t2_event_source`,`a`.`t2_event_source` AS `id_t2_event_source`,`a`.`t2_event_data` AS `t2_event_data`,`a`.`cancel_reason` AS `cancel_reason`,`b`.`event_type` AS `event_type`,(select `msf_log`.`id_msf` from `msf_log` where (`msf_log`.`id_event` = `a`.`id_event`) limit 1) AS `id_msf`,`d`.`id_building` AS `id_building`,`d`.`building` AS `building`,`d`.`id_wing` AS `id_wing`,`d`.`wing` AS `wing`,`d`.`id_room` AS `id_room`,`d`.`room` AS `room`,`d`.`bed` AS `bed`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`a`.`t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t1_date`,date_format(from_unixtime((`a`.`t2` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t2_date`,`a`.`response_time` AS `response_time`,`a`.`activity_time` AS `activity_time`,`a`.`total_time` AS `total_time`,concat('',sec_to_time(`a`.`response_time`)) AS `response`,concat('',sec_to_time(`a`.`activity_time`)) AS `activity`,concat('',sec_to_time(`a`.`total_time`)) AS `total`,group_concat(`c`.`result` order by `c`.`result` ASC separator ',') AS `attendances` from ((((`events` `a` join `event_types` `b` on((`a`.`id_event_type` = `b`.`id_event_type`))) left join `view_msf_log` `c` on((`a`.`id_event` = `c`.`id_event`))) join `view_beds` `d` on((`a`.`id_bed` = `d`.`id_bed`))) join `event_categories` `e` on((`b`.`id_event_category` = `e`.`id_event_category`))) group by `a`.`id_event`;

ALTER TABLE `event_types` 
ADD COLUMN `preferred` BIT NULL DEFAULT 0 AFTER `timeout`;

# ---------------------------------------------------------
# --- Adicionar novo fluxo de serviços + usuário GESTOR ---
# ---------------------------------------------------------
update mv_events SET id_mv_event = id_mv_event * 100;
update mv_events set id_mv_event=1 WHERE id_mv_event=100;
insert into mv_events (id_mv_event, mv_event) values (2, 'Aguardando alta administrativa');
update mv_events set id_mv_event=3 WHERE id_mv_event=500;
update mv_events set id_mv_event=4 WHERE id_mv_event=200;
insert into mv_events (id_mv_event, mv_event) values (5, 'Aguardando limpeza');
insert into mv_events (id_mv_event, mv_event) values (6, 'Limpeza');
insert into mv_events (id_mv_event, mv_event) values (7, 'Aguardando pós-limpeza');
update mv_events set id_mv_event=8 WHERE id_mv_event=300;
insert into mv_events (id_mv_event, mv_event) values (9, 'Aguardando manutenção');
update mv_events set id_mv_event=10 WHERE id_mv_event=400;

CREATE TABLE `services` (
  `id_service` INT NOT NULL AUTO_INCREMENT,
  `start_epoch` BIGINT NOT NULL,
  `end_epoch` BIGINT NULL,
  PRIMARY KEY (`id_service`));

ALTER TABLE `events` 
ADD COLUMN `id_service` INT NULL AFTER `cancel_reason`,
ADD INDEX `fk_events_services_idx` (`id_service` ASC);
ALTER TABLE `events` 
ADD CONSTRAINT `fk_events_services`
  FOREIGN KEY (`id_service`)
  REFERENCES `services` (`id_service`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;

UPDATE user_rights SET id_user_rights=id_user_rights * 10 WHERE id_user_rights > 1;
INSERT INTO user_rights (id_user_rights, user_rights) VALUES (2, 'Gestor');
UPDATE user_rights SET id_user_rights=3 WHERE id_user_rights=20;
UPDATE user_rights SET id_user_rights=4 WHERE id_user_rights=30;
UPDATE user_rights SET user_rights='Auxiliar' WHERE id_user_rights=0;
UPDATE user_rights SET user_rights='Analista' WHERE id_user_rights=1;
UPDATE user_rights SET user_rights='Gestor' WHERE id_user_rights=2;
UPDATE user_rights SET user_rights='Supervisor' WHERE id_user_rights=3;
UPDATE user_rights SET user_rights='Administrador' WHERE id_user_rights=4;

# --------------------------------------
-- Remover migrações de r4 para sl ---
# --------------------------------------
DROP VIEW IF EXISTS view_attendances;
DROP TABLE IF EXISTS attendances;
DROP TABLE IF EXISTS cards;
DROP VIEW IF EXISTS view_reader_interfaces;
DROP TABLE IF EXISTS readers;
DROP TABLE IF EXISTS reader_interfaces;
DROP TABLE IF EXISTS exit_reasons;

# -----------------------------------------------------------------------------
# --- Suporte a leitoras de cartões / atendimento espontaneo / rauland rtls ---
# -----------------------------------------------------------------------------

CREATE TABLE `cards` (
  `id_card` int(11) NOT NULL AUTO_INCREMENT,
  `card` bigint(20) NOT NULL,
  `username` varchar(150) NOT NULL,
  PRIMARY KEY (`id_card`),
  UNIQUE KEY `card_UNIQUE` (`card`)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;
CREATE TABLE `reader_interfaces` (
  `id_interface` int(11) NOT NULL AUTO_INCREMENT,
  `interface` varchar(45) NOT NULL,
  `settings` varchar(255) NOT NULL,
  PRIMARY KEY (`id_interface`),
  UNIQUE KEY `interface_UNIQUE` (`interface`)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;
CREATE TABLE `readers` (
  `id_reader` int(11) NOT NULL AUTO_INCREMENT,
  `reader` varchar(45) NOT NULL,
  `id_interface` int(11) NOT NULL,
  `address` int(11) NOT NULL,
  `rauland` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id_reader`),
  UNIQUE KEY `reader_UNIQUE` (`id_interface`,`reader`),
  CONSTRAINT `fk_readers_reader_interfaces` FOREIGN KEY (`id_interface`) REFERENCES `reader_interfaces` (`id_interface`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;

CREATE TABLE `exit_reasons` (
  `id_exit_reason` int(11) NOT NULL,
  `exit_reason` varchar(45) NOT NULL,
  PRIMARY KEY (`id_exit_reason`)
) ENGINE=InnoDB DEFAULT CHARSET=latin1;
# id_exit_reason, exit_reason
INSERT INTO exit_reasons (id_exit_reason, exit_reason)
VALUES (0, 'Normal'), (1, 'Tempo excedido para saída'), (2, 'Nova entrada sem saída'), (3, 'Sobreposição de eventos'); 

CREATE TABLE `attendances` (
  `id_attendance` int(11) NOT NULL AUTO_INCREMENT,
  `id_event` int(11) DEFAULT NULL,
  `id_exit_reason` int(11) DEFAULT NULL,
  `id_card` int(11) DEFAULT NULL,
  `card` bigint(20) NOT NULL,
  `username` varchar(150) NOT NULL,
  `enter_epoch` bigint(20) NOT NULL,
  `exit_epoch` bigint(20) DEFAULT NULL,
  PRIMARY KEY (`id_attendance`),
  KEY `fk_presences_exit_reasons_idx` (`id_exit_reason`),
  KEY `fk_presences_events_idx` (`id_event`),
  KEY `fk_presences_cards_idx` (`id_card`),
  CONSTRAINT `fk_presences_cards` FOREIGN KEY (`id_card`) REFERENCES `cards` (`id_card`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `fk_presences_events` FOREIGN KEY (`id_event`) REFERENCES `events` (`id_event`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_presences_exit_reasons` FOREIGN KEY (`id_exit_reason`) REFERENCES `exit_reasons` (`id_exit_reason`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;

ALTER TABLE `beds` 
CHANGE COLUMN `r4` `r4` VARCHAR(45) NULL ;

ALTER TABLE `beds` 
ADD COLUMN `id_reader` INT NULL AFTER `hl7`,
ADD INDEX `fk_beds_1_idx` (`id_reader` ASC);
ALTER TABLE `beds` 
ADD CONSTRAINT `fk_beds_1`
  FOREIGN KEY (`id_reader`)
  REFERENCES `readers` (`id_reader`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;

ALTER TABLE `rooms` 
CHANGE COLUMN `r4` `r4` VARCHAR(45) NULL;

ALTER TABLE `wings` 
CHANGE COLUMN `r4` `r4` VARCHAR(45) NULL,
DROP INDEX `wing_UNIQUE` ,
ADD UNIQUE INDEX `wing_UNIQUE` (`wing` ASC, `id_building` ASC);

DELIMITER $$
CREATE PROCEDURE `addBuilding`()
BEGIN
	SELECT IFNULL(CONCAT(MAX(building),'2'), 'Nova unidade') INTO @new_building FROM buildings WHERE building LIKE 'Nova unidade%';
	INSERT INTO buildings (building) VALUES (@new_building);    
	SELECT LAST_INSERT_ID() into @new_building_id;
    
	SET @new_wing = 'Nova ala';
	INSERT INTO wings (id_building, wing) VALUES (@new_building_id, @new_wing);    
	SELECT LAST_INSERT_ID() into @new_wing_id;

	SET @new_room = 'Novo quarto';
	INSERT INTO rooms (id_wing, room) VALUES (@new_wing_id, @new_room);    
	SELECT LAST_INSERT_ID() into @new_room_id;

	SET @new_bed = 'Novo leito';
	INSERT INTO beds (id_room, bed) VALUES (@new_room_id, @new_bed);    
	
    SELECT 
		@new_building AS building, @new_building_id AS id_building, 
        @new_wing AS wing, @new_wing_id AS id_wing,
        @new_room AS room, @new_room_id AS id_room,
        @new_bed AS bed, LAST_INSERT_ID() id_bed;
END$$
DELIMITER ;

DELIMITER $$
CREATE PROCEDURE `addWing`(parentId int)
BEGIN
	SELECT IFNULL(CONCAT(MAX(wing),'2'), 'Nova ala') INTO @new_wing FROM wings WHERE id_building=parentId AND wing LIKE 'Nova ala%';
	INSERT INTO wings (id_building, wing) VALUES (parentId, @new_wing);    
	SELECT LAST_INSERT_ID() into @new_wing_id;
    
	SET @new_room = 'Novo quarto';
	INSERT INTO rooms (id_wing, room) VALUES (@new_wing_id, @new_room);    
	SELECT LAST_INSERT_ID() into @new_room_id;

	SET @new_bed = 'Novo leito';
	INSERT INTO beds (id_room, bed) VALUES (@new_room_id, @new_bed);    
	
    SELECT 
        @new_wing AS wing, @new_wing_id AS id_wing,
        @new_room AS room, @new_room_id AS id_room,
        @new_bed AS bed, LAST_INSERT_ID() id_bed;
END$$
DELIMITER ;

DELIMITER $$
CREATE PROCEDURE `addRoom`(parentId int)
BEGIN
	SELECT IFNULL(CONCAT(MAX(room),'2'), 'Novo quarto') INTO @new_room FROM rooms WHERE id_wing=parentId AND room LIKE 'Novo quarto%';
	INSERT INTO rooms (id_wing, room) VALUES (parentId, @new_room);    
	SELECT LAST_INSERT_ID() into @new_room_id;
    
	SET @new_bed = 'Novo leito';
	INSERT INTO beds (id_room, bed) VALUES (@new_room_id, @new_bed);    
	
    SELECT 
        @new_room AS room, @new_room_id AS id_room,
        @new_bed AS bed, LAST_INSERT_ID() id_bed;
END$$
DELIMITER ;

DELIMITER $$
CREATE PROCEDURE `addBed`(parentId int)
BEGIN
	SELECT IFNULL(CONCAT(MAX(bed),'2'), 'Novo leito') INTO @new_bed FROM beds WHERE id_room=parentId AND bed LIKE 'Novo leito%';
	INSERT INTO beds (id_room, bed) VALUES (parentId, @new_bed);    
	
    SELECT 
        @new_bed AS bed, LAST_INSERT_ID() AS id_bed;
END$$
DELIMITER ;

ALTER TABLE `event_types` 
CHANGE COLUMN `r4` `r4` VARCHAR(45) NULL ;
UPDATE event_types SET event_type='Atendimento espontâneo', r4=null, background='#CCFFFF', color='#000000' WHERE id_event_type=0;

CREATE TABLE `badges` (
  `id_badge` INT NOT NULL AUTO_INCREMENT,
  `badge_name` VARCHAR(255) NOT NULL,
  `badge` BIGINT NOT NULL,
  PRIMARY KEY (`id_badge`),
  UNIQUE INDEX `badge_UNIQUE` (`badge` ASC));
  
ALTER TABLE `attendances` 
ADD COLUMN `id_badge` INT NULL AFTER `id_card`,
ADD INDEX `fk_attendances_1_idx` (`id_badge` ASC);
ALTER TABLE `attendances` 
ADD CONSTRAINT `fk_attendances_1`
  FOREIGN KEY (`id_badge`)
  REFERENCES `badges` (`id_badge`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;
    
CREATE TABLE `text_calls` (
  `id_text_call` int(11) NOT NULL AUTO_INCREMENT,
  `text_call` varchar(128) NOT NULL,
  `destination` varchar(4) NOT NULL,
  `event_types` text,
  `locations` text,
  PRIMARY KEY (`id_text_call`),
  UNIQUE KEY `extension_UNIQUE` (`destination`)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;
  
drop view view_event_categories;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_event_categories` AS select `a`.`id_event_category` AS `id_event_category`,`a`.`event_category` AS `event_category`,`b`.`id_event_type` AS `id_event_type`,`b`.`event_type` AS `event_type` from (`event_categories` `a` left join `event_types` `b` on((`a`.`id_event_category` = `b`.`id_event_category`))) order by `a`.`event_category`,`b`.`event_type`;
drop view view_beds;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_beds` AS select `c`.`id_building` AS `id_building`,`c`.`building` AS `building`,`c`.`id_wing` AS `id_wing`,`c`.`wing` AS `wing`,`a`.`id_room` AS `id_room`,`b`.`room` AS `room`,`a`.`id_bed` AS `id_bed`,`a`.`bed` AS `bed`,`c`.`r4` AS `r4_wing`,`b`.`r4` AS `r4_room`,`a`.`r4` AS `r4`,`a`.`id_mv_bed` AS `id_mv_bed`,`a`.`extension` AS `extension`,`a`.`hl7` AS `hl7`,`a`.`id_reader` AS `id_reader`,(select group_concat(concat(`e`.`event_type`,':',`r`.`tap_rule`) order by `e`.`event_type` ASC separator ',') from ((`bed_tap_actions` `x` left join `event_types` `e` on((`e`.`id_event_type` = `x`.`id_event_type`))) left join `tap_rules` `r` on((`r`.`id_tap_rule` = `x`.`id_tap_rule`))) where (`x`.`id_bed` = `a`.`id_bed`) group by `x`.`id_bed`) AS `tap_actions`,(select group_concat(concat(`e`.`event_type`,':',`m`.`msf_rrt_setup`) order by `e`.`event_type` ASC separator ',') from ((`bed_msf_actions` `x` left join `event_types` `e` on((`e`.`id_event_type` = `x`.`id_event_type`))) left join `msf_rrt_setup` `m` on((`m`.`id_msf_rrt_setup` = `x`.`id_msf_rrt_setup`))) where (`x`.`id_bed` = `a`.`id_bed`) group by `x`.`id_bed`) AS `msf_actions` from ((`beds` `a` join `rooms` `b` on((`a`.`id_room` = `b`.`id_room`))) join `view_wings` `c` on((`b`.`id_wing` = `c`.`id_wing`)));
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_readers` AS select `a`.`id_reader` AS `id_reader`,`a`.`id_interface` AS `id_interface`,`a`.`address` AS `address`,`a`.`reader` AS `reader`,`b`.`interface` AS `interface`,`a`.`rauland` AS `rauland`,group_concat(concat(`c`.`wing`,'-',`c`.`room`,':',`c`.`bed`) separator ',') AS `beds` from ((`readers` `a` join `reader_interfaces` `b` on((`a`.`id_interface` = `b`.`id_interface`))) left join `view_beds` `c` on((`a`.`id_reader` = `c`.`id_reader`))) group by `a`.`id_reader`;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_attendances` AS select `a`.`id_attendance` AS `id_attendance`,`a`.`id_event` AS `id_event`,`a`.`id_exit_reason` AS `id_exit_reason`,`a`.`id_card` AS `id_card`,`a`.`card` AS `card`,`a`.`username` AS `username`,`a`.`enter_epoch` AS `enter_epoch`,`a`.`exit_epoch` AS `exit_epoch`,(((`a`.`exit_epoch` - `a`.`enter_epoch`) / 1000) DIV 1) AS `elapsed`,sec_to_time(floor(((`a`.`exit_epoch` - `a`.`enter_epoch`) / 1000))) AS `elapsed_fmt`,date_format(from_unixtime((`a`.`exit_epoch` / 1000)),'%d/%m/%Y %H:%i:%s') AS `exit_date`,date_format(from_unixtime((`a`.`enter_epoch` / 1000)),'%d/%m/%Y %H:%i:%s') AS `enter_date`,`c`.`id_event_type` AS `id_event_type`,`c`.`event_type` AS `event_type`,`d`.`id_wing` AS `id_wing`,`d`.`id_building` AS `id_building`,`d`.`building` AS `building`,`d`.`wing` AS `wing`,`d`.`room` AS `room`,`d`.`bed` AS `bed`,`e`.`exit_reason` AS `exit_reason`,`f`.`id_event_category` AS `id_event_category`,`f`.`event_category` AS `event_category`,`a`.`id_badge` AS `id_badge`,`g`.`badge` AS `badge`,`g`.`badge_name` AS `badge_name` from ((((((`attendances` `a` join `events` `b` on((`a`.`id_event` = `b`.`id_event`))) join `event_types` `c` on((`b`.`id_event_type` = `c`.`id_event_type`))) join `view_beds` `d` on((`b`.`id_bed` = `d`.`id_bed`))) join `exit_reasons` `e` on((`a`.`id_exit_reason` = `e`.`id_exit_reason`))) join `event_categories` `f` on((`c`.`id_event_category` = `f`.`id_event_category`))) left join `badges` `g` on((`a`.`id_badge` = `g`.`id_badge`)));
drop view view_events;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_events` AS select `a`.`id_event` AS `id_event`,`e`.`event_category` AS `event_category`,`e`.`id_event_category` AS `id_event_category`,`a`.`id_event_type` AS `id_event_type`,`a`.`id_bed` AS `id_bed`,`a`.`t0` AS `t0`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t0_event_source` = `event_sources`.`id_event_source`)) AS `t0_event_source`,`a`.`t0_event_source` AS `id_t0_event_source`,`a`.`t0_event_data` AS `t0_event_data`,`a`.`t1` AS `t1`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t1_event_source` = `event_sources`.`id_event_source`)) AS `t1_event_source`,`a`.`t1_event_source` AS `id_t1_event_source`,`a`.`t1_event_data` AS `t1_event_data`,`a`.`t2` AS `t2`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t2_event_source` = `event_sources`.`id_event_source`)) AS `t2_event_source`,`a`.`t2_event_source` AS `id_t2_event_source`,`a`.`t2_event_data` AS `t2_event_data`,`a`.`cancel_reason` AS `cancel_reason`,`b`.`event_type` AS `event_type`,(select `msf_log`.`id_msf` from `msf_log` where (`msf_log`.`id_event` = `a`.`id_event`) limit 1) AS `id_msf`,`d`.`id_building` AS `id_building`,`d`.`building` AS `building`,`d`.`id_wing` AS `id_wing`,`d`.`wing` AS `wing`,`d`.`id_room` AS `id_room`,`d`.`room` AS `room`,`d`.`bed` AS `bed`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`a`.`t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t1_date`,date_format(from_unixtime((`a`.`t2` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t2_date`,`a`.`response_time` AS `response_time`,`a`.`activity_time` AS `activity_time`,`a`.`total_time` AS `total_time`,concat('',sec_to_time(`a`.`response_time`)) AS `response`,concat('',sec_to_time(`a`.`activity_time`)) AS `activity`,concat('',sec_to_time(`a`.`total_time`)) AS `total`,group_concat(`c`.`result` order by `c`.`result` ASC separator ',') AS `handset_attendances`,group_concat(concat(`cc`.`username`,' (',sec_to_time(floor(((`cc`.`exit_epoch` - `cc`.`enter_epoch`) / 1000))),')') separator ',') AS `card_attendances` from (((((`events` `a` join `event_types` `b` on((`a`.`id_event_type` = `b`.`id_event_type`))) left join `view_msf_log` `c` on((`a`.`id_event` = `c`.`id_event`))) left join `attendances` `cc` on((`a`.`id_event` = `cc`.`id_event`))) join `view_beds` `d` on((`a`.`id_bed` = `d`.`id_bed`))) join `event_categories` `e` on((`b`.`id_event_category` = `e`.`id_event_category`))) group by `a`.`id_event`;

INSERT INTO alarm_types (id_alarm_type, alarm_type)
VALUES
(14, 'Conexão com RBI'),
(15, 'Falha na alocação no pool Rauland'),
(16, 'Conexão com leitoras RFID'),
(17, 'Cartão inválido'),
(18, 'Tempo excedido aguardando saída'),
(19, 'Nova entrada sem saída');

UPDATE alarm_types SET alarm_type='Rauland TAP: conexão' WHERE id_alarm_type=1;
UPDATE alarm_types SET alarm_type='Transmissor TAP: conexão' WHERE id_alarm_type=2;
UPDATE alarm_types SET alarm_type='Spectralink: conexão' WHERE id_alarm_type=3;
UPDATE alarm_types SET alarm_type='Rauland TAP: mensagem inválida' WHERE id_alarm_type=4;
UPDATE alarm_types SET alarm_type='Transmissor TAP: mensagem não enviada' WHERE id_alarm_type=5;
UPDATE alarm_types SET alarm_type='Ramal móvel: bateria' WHERE id_alarm_type=6;
UPDATE alarm_types SET alarm_type='Ramal móvel: sinal' WHERE id_alarm_type=7;
UPDATE alarm_types SET alarm_type='TRR: rejeição total' WHERE id_alarm_type=8;
UPDATE alarm_types SET alarm_type='TRR: atraso para aceite' WHERE id_alarm_type=9;
UPDATE alarm_types SET alarm_type='TRR: atraso para início' WHERE id_alarm_type=10;
UPDATE alarm_types SET alarm_type='TRR: atraso para finalização' WHERE id_alarm_type=11;
UPDATE alarm_types SET alarm_type='TRR: finalização incorreta' WHERE id_alarm_type=12;
UPDATE alarm_types SET alarm_type='MV: falha na atualização do leito' WHERE id_alarm_type=13;
UPDATE alarm_types SET alarm_type='Rauland RTLS: conexão' WHERE id_alarm_type=14;
UPDATE alarm_types SET alarm_type='Rauland RTLS: Falha na alocação no pool de identificações' WHERE id_alarm_type=15;
UPDATE alarm_types SET alarm_type='RFID: conexão' WHERE id_alarm_type=16;
UPDATE alarm_types SET alarm_type='RFID: cartão inválido' WHERE id_alarm_type=17;
UPDATE alarm_types SET alarm_type='RFID: tempo excedido aguardando saída' WHERE id_alarm_type=18;
UPDATE alarm_types SET alarm_type='RFID: nova entrada sem saída' WHERE id_alarm_type=19;

TRUNCATE TABLE alarms;
ALTER TABLE `alarms` 
ADD INDEX `index_alarm_epoch` (`alarm_epoch` ASC);

# ------------------
# --- Transporte ---
# ------------------
CREATE TABLE `transport_reasons` (
  `id_transport_reason` int(11) NOT NULL AUTO_INCREMENT,
  `transport_reason` varchar(45) NOT NULL,
  PRIMARY KEY (`id_transport_reason`),
  UNIQUE KEY `transport_reason_UNIQUE` (`transport_reason`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=latin1;

CREATE TABLE `transport_types` (
  `id_transport_type` int(11) NOT NULL AUTO_INCREMENT,
  `transport_type` varchar(45) NOT NULL,
  PRIMARY KEY (`id_transport_type`),
  UNIQUE KEY `transport_type_UNIQUE` (`transport_type`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=latin1;

CREATE TABLE `transports` (
  `id_transport` int(11) NOT NULL AUTO_INCREMENT,
  `t0_event_source` int(11) NOT NULL,
  `t0_event_data` varchar(45) NOT NULL,
  `id_transport_type` int(11) NOT NULL,
  `id_transport_reason` int(11) NOT NULL,
  `id_patient` varchar(45) NOT NULL,
  `patient_name` varchar(128) NOT NULL,
  `patient_birthdate` date NOT NULL,
  `id_bed0` int(11) NOT NULL,
  `id_bed1` int(11) NOT NULL,
  `remark` varchar(128) DEFAULT NULL,
  `t1_event_source` int(11) DEFAULT NULL,
  `t1_event_data` varchar(45) DEFAULT NULL,
  `t2_event_source` int(11) DEFAULT NULL,
  `t2_event_data` varchar(45) DEFAULT NULL,
  `t3_event_source` int(11) DEFAULT NULL,
  `t3_event_data` varchar(45) DEFAULT NULL,
  `t0` bigint(20) NOT NULL,
  `t1` bigint(20) DEFAULT NULL,
  `t2` bigint(20) DEFAULT NULL,
  `t3` bigint(20) DEFAULT NULL,
  `accept_time` int(11) DEFAULT NULL,
  `response_time` int(11) DEFAULT NULL,
  `activity_time` int(11) DEFAULT NULL,
  `total_time` int(11) DEFAULT NULL,
  `cancel_reason` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id_transport`),
  KEY `index2` (`id_patient`),
  KEY `fk_transports_1_idx` (`id_transport_type`),
  KEY `fk_transports_2_idx` (`id_transport_reason`),
  KEY `fk_transports_3_idx` (`id_bed0`),
  KEY `fk_transports_4_idx` (`id_bed1`),
  KEY `fk_transports_5_idx` (`t0_event_source`),
  KEY `fk_transports_6_idx` (`t1_event_source`),
  KEY `fk_transports_7_idx` (`t2_event_source`),
  KEY `fk_transports_8_idx` (`t3_event_source`),
  CONSTRAINT `fk_transports_1` FOREIGN KEY (`id_transport_type`) REFERENCES `transport_types` (`id_transport_type`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_transports_2` FOREIGN KEY (`id_transport_reason`) REFERENCES `transport_reasons` (`id_transport_reason`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_transports_3` FOREIGN KEY (`id_bed0`) REFERENCES `beds` (`id_bed`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_transports_4` FOREIGN KEY (`id_bed1`) REFERENCES `beds` (`id_bed`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_transports_5` FOREIGN KEY (`t0_event_source`) REFERENCES `event_sources` (`id_event_source`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_transports_6` FOREIGN KEY (`t1_event_source`) REFERENCES `event_sources` (`id_event_source`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_transports_7` FOREIGN KEY (`t2_event_source`) REFERENCES `event_sources` (`id_event_source`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_transports_8` FOREIGN KEY (`t3_event_source`) REFERENCES `event_sources` (`id_event_source`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=29 DEFAULT CHARSET=latin1;

ALTER TABLE `msf_log` 
DROP FOREIGN KEY `fk_msf_log_1`;
ALTER TABLE `msf_log` 
CHANGE COLUMN `id_event` `id_event` INT(11) NULL ,
ADD COLUMN `id_transport` INT NULL AFTER `id_event`,
ADD INDEX `fk_msf_log_4_idx` (`id_transport` ASC);
ALTER TABLE `msf_log` 
ADD CONSTRAINT `fk_msf_log_1`
  FOREIGN KEY (`id_event`)
  REFERENCES `events` (`id_event`)
  ON DELETE CASCADE
  ON UPDATE CASCADE,
ADD CONSTRAINT `fk_msf_log_4`
  FOREIGN KEY (`id_transport`)
  REFERENCES `transports` (`id_transport`)
  ON DELETE CASCADE
  ON UPDATE CASCADE;
  
ALTER TABLE `broadcast_groups` 
ADD COLUMN `transport` BIT NULL AFTER `broadcast_code`,
ADD UNIQUE INDEX `transport_UNIQUE` (`transport` ASC);

drop view view_broadcast_groups;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_broadcast_groups` AS select `a`.`id_broadcast_group` AS `id_broadcast_group`,`a`.`broadcast_code` AS `broadcast_code`,`a`.`broadcast_group` AS `broadcast_group`,`a`.`transport` AS `transport`,group_concat(`c`.`handset_desc` order by `c`.`address` ASC separator ',') AS `handset_list`,count(`c`.`id_handset`) AS `handset_count` from ((`broadcast_groups` `a` left join `handset_groups` `b` on((`a`.`id_broadcast_group` = `b`.`id_broadcast_group`))) left join `view_handsets` `c` on((`b`.`id_handset` = `c`.`id_handset`))) group by `a`.`id_broadcast_group`;

CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_msf_log2` AS select `a`.`id_msf_log` AS `id_msf_log`,`a`.`id_transport` AS `id_transport`,`b`.`id_patient` AS `id_patient`,`b`.`patient_name` AS `patient_name`,`a`.`id_msf` AS `id_msf`,`a`.`id_handset` AS `id_handset`,`a`.`id_msf_state` AS `id_msf_state`,`a`.`s0_t0` AS `s0_t0`,`a`.`s0_t1` AS `s0_t1`,`a`.`s1_t0` AS `s1_t0`,`a`.`s1_t1` AS `s1_t1`,`a`.`s2_t0` AS `s2_t0`,`a`.`s2_t1` AS `s2_t1`,(((`a`.`s0_t1` - `b`.`t0`) / 1000) DIV 1) AS `s0_elapsed`,(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000) DIV 1) AS `s1_elapsed`,(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000) DIV 1) AS `s2_elapsed`,sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) AS `s0_elapsed_fmt`,sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) AS `s1_elapsed_fmt`,sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) AS `s2_elapsed_fmt`,date_format(from_unixtime((`a`.`s0_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s0_date`,date_format(from_unixtime((`a`.`s1_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s1_date`,date_format(from_unixtime((`a`.`s2_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s2_date`,`b`.`t0` AS `t0`,date_format(from_unixtime((`b`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,`b`.`id_transport_type` AS `id_transport_type`,`c`.`transport_type` AS `transport_type`,`b`.`id_transport_reason` AS `id_transport_reason`,`d`.`transport_reason` AS `transport_reason`,`e`.`id_building` AS `id_building0`,`e`.`building` AS `building0`,`e`.`id_wing` AS `id_wing0`,`e`.`wing` AS `wing0`,`e`.`room` AS `room0`,`e`.`bed` AS `bed0`,`f`.`id_building` AS `id_building1`,`f`.`building` AS `building1`,`f`.`id_wing` AS `id_wing1`,`f`.`wing` AS `wing1`,`f`.`room` AS `room1`,`f`.`bed` AS `bed1`,`g`.`msf_state` AS `msf_state`,`h`.`handset` AS `handset`,`h`.`address` AS `address`,concat(`h`.`handset`,' [',`g`.`msf_state`,' ',convert((case when (`a`.`id_msf_state` = 1) then sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) when (`a`.`id_msf_state` = 2) then sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) when (`a`.`id_msf_state` = 3) then sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) else '' end) using latin1),']') AS `result` from (((((((`msf_log` `a` join `transports` `b` on((`a`.`id_transport` = `b`.`id_transport`))) join `transport_types` `c` on((`b`.`id_transport_type` = `c`.`id_transport_type`))) join `transport_reasons` `d` on((`b`.`id_transport_reason` = `b`.`id_transport_reason`))) join `view_beds` `e` on((`b`.`id_bed0` = `e`.`id_bed`))) join `view_beds` `f` on((`b`.`id_bed1` = `f`.`id_bed`))) join `msf_states` `g` on((`a`.`id_msf_state` = `g`.`id_msf_state`))) join `handsets` `h` on((`a`.`id_handset` = `h`.`id_handset`)));
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_transports` AS select `a`.`id_transport` AS `id_transport`,`a`.`id_patient` AS `id_patient`,`a`.`patient_name` AS `patient_name`,`b`.`transport_type` AS `transport_type`,`c`.`transport_reason` AS `transport_reason`,`a`.`id_transport_type` AS `id_transport_type`,`a`.`id_transport_reason` AS `id_transport_reason`,`a`.`t0` AS `t0`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t0_event_source` = `event_sources`.`id_event_source`)) AS `t0_event_source`,`a`.`t0_event_source` AS `id_t0_event_source`,`a`.`t0_event_data` AS `t0_event_data`,`a`.`t1` AS `t1`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t1_event_source` = `event_sources`.`id_event_source`)) AS `t1_event_source`,`a`.`t1_event_source` AS `id_t1_event_source`,`a`.`t1_event_data` AS `t1_event_data`,`a`.`t2` AS `t2`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t2_event_source` = `event_sources`.`id_event_source`)) AS `t2_event_source`,`a`.`t2_event_source` AS `id_t2_event_source`,`a`.`t2_event_data` AS `t2_event_data`,`a`.`t3` AS `t3`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t3_event_source` = `event_sources`.`id_event_source`)) AS `t3_event_source`,`a`.`t3_event_source` AS `id_t3_event_source`,`a`.`t3_event_data` AS `t3_event_data`,`a`.`cancel_reason` AS `cancel_reason`,(select `msf_log`.`id_msf` from `msf_log` where (`msf_log`.`id_transport` = `a`.`id_transport`) limit 1) AS `id_msf`,`e`.`id_building` AS `id_building0`,`e`.`building` AS `building0`,`e`.`id_wing` AS `id_wing0`,`e`.`wing` AS `wing0`,`e`.`room` AS `room0`,`e`.`bed` AS `bed0`,`f`.`id_building` AS `id_building1`,`f`.`building` AS `building1`,`f`.`id_wing` AS `id_wing1`,`f`.`wing` AS `wing1`,`f`.`room` AS `room1`,`f`.`bed` AS `bed1`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`a`.`t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t1_date`,date_format(from_unixtime((`a`.`t2` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t2_date`,date_format(from_unixtime((`a`.`t3` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t3_date`,`a`.`accept_time` AS `accept_time`,`a`.`response_time` AS `response_time`,`a`.`activity_time` AS `activity_time`,`a`.`total_time` AS `total_time`,concat('',sec_to_time(`a`.`accept_time`)) AS `accept`,concat('',sec_to_time(`a`.`response_time`)) AS `response`,concat('',sec_to_time(`a`.`activity_time`)) AS `activity`,concat('',sec_to_time(`a`.`total_time`)) AS `total`,group_concat(`d`.`result` order by `d`.`result` ASC separator ',') AS `handset_attendances` from (((((`transports` `a` join `transport_types` `b` on((`a`.`id_transport_type` = `b`.`id_transport_type`))) join `transport_reasons` `c` on((`a`.`id_transport_reason` = `c`.`id_transport_reason`))) left join `view_msf_log2` `d` on((`a`.`id_transport` = `d`.`id_transport`))) join `view_beds` `e` on((`a`.`id_bed0` = `e`.`id_bed`))) join `view_beds` `f` on((`a`.`id_bed1` = `f`.`id_bed`))) group by `a`.`id_transport`;

# --------------------
# --- Login Ramais ---
# --------------------
CREATE TABLE `handset_logins` (
  `id_handset_login` int(11) NOT NULL AUTO_INCREMENT,
  `id_broadcast_group` int(11) DEFAULT NULL,
  `handset_login` varchar(45) NOT NULL,
  `username` varchar(255) NOT NULL,
  PRIMARY KEY (`id_handset_login`),
  UNIQUE KEY `handset_login_UNIQUE` (`handset_login`),
  UNIQUE KEY `user_name_UNIQUE` (`username`),
  KEY `fk_handset_logins_1_idx` (`id_broadcast_group`),
  CONSTRAINT `fk_handset_logins_1` FOREIGN KEY (`id_broadcast_group`) 
  REFERENCES `broadcast_groups` (`id_broadcast_group`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=latin1;


ALTER TABLE `handsets` 
ADD COLUMN `id_handset_login` INT NULL AFTER `rssi4`,
ADD COLUMN `login_time` BIGINT NULL AFTER `id_handset_login`,
ADD INDEX `fk_handsets_2_idx` (`id_handset_login` ASC);
ALTER TABLE `handsets` 
ADD CONSTRAINT `fk_handsets_2`
  FOREIGN KEY (`id_handset_login`)
  REFERENCES `handset_logins` (`id_handset_login`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;

ALTER TABLE `msf_log` 
ADD COLUMN `id_handset_login` INT NULL AFTER `s2_t1`,
ADD INDEX `fk_msf_log_5_idx` (`id_handset_login` ASC);
ALTER TABLE `msf_log` 
ADD CONSTRAINT `fk_msf_log_5`
  FOREIGN KEY (`id_handset_login`)
  REFERENCES `handset_logins` (`id_handset_login`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;

drop view view_msf_log;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_msf_log` AS select `a`.`id_msf_log` AS `id_msf_log`,`a`.`id_event` AS `id_event`,`a`.`id_msf` AS `id_msf`,`a`.`id_handset` AS `id_handset`,`a`.`id_msf_state` AS `id_msf_state`,`a`.`s0_t0` AS `s0_t0`,`a`.`s0_t1` AS `s0_t1`,`a`.`s1_t0` AS `s1_t0`,`a`.`s1_t1` AS `s1_t1`,`a`.`s2_t0` AS `s2_t0`,`a`.`s2_t1` AS `s2_t1`,(((`a`.`s0_t1` - `b`.`t0`) / 1000) DIV 1) AS `s0_elapsed`,(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000) DIV 1) AS `s1_elapsed`,(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000) DIV 1) AS `s2_elapsed`,sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) AS `s0_elapsed_fmt`,sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) AS `s1_elapsed_fmt`,sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) AS `s2_elapsed_fmt`,date_format(from_unixtime((`a`.`s0_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s0_date`,date_format(from_unixtime((`a`.`s1_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s1_date`,date_format(from_unixtime((`a`.`s2_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s2_date`,`b`.`t0` AS `t0`,date_format(from_unixtime((`b`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,`g`.`id_event_category` AS `id_event_category`,`g`.`event_category` AS `event_category`,`c`.`id_event_type` AS `id_event_type`,`c`.`event_type` AS `event_type`,`d`.`id_building` AS `id_building`,`d`.`building` AS `building`,`d`.`id_wing` AS `id_wing`,`d`.`wing` AS `wing`,`d`.`room` AS `room`,`d`.`bed` AS `bed`,`e`.`msf_state` AS `msf_state`,`f`.`handset` AS `handset`,`f`.`address` AS `address`,concat(ifnull(`h`.`username`,`f`.`handset`),' [',`e`.`msf_state`,' ',convert((case when (`a`.`id_msf_state` = 1) then sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) when (`a`.`id_msf_state` = 2) then sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) when (`a`.`id_msf_state` = 3) then sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) else '' end) using latin1),']') AS `result`,`h`.`id_handset_login` AS `id_handset_login`,`h`.`handset_login` AS `handset_login`,`h`.`username` AS `username` from (((((((`msf_log` `a` join `events` `b` on((`a`.`id_event` = `b`.`id_event`))) join `event_types` `c` on((`b`.`id_event_type` = `c`.`id_event_type`))) join `view_beds` `d` on((`b`.`id_bed` = `d`.`id_bed`))) join `msf_states` `e` on((`a`.`id_msf_state` = `e`.`id_msf_state`))) join `handsets` `f` on((`a`.`id_handset` = `f`.`id_handset`))) join `event_categories` `g` on((`c`.`id_event_category` = `g`.`id_event_category`))) left join `handset_logins` `h` on((`a`.`id_handset_login` = `h`.`id_handset_login`)));
drop view view_msf_log2;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_msf_log2` AS select `a`.`id_msf_log` AS `id_msf_log`,`a`.`id_transport` AS `id_transport`,`b`.`id_patient` AS `id_patient`,`b`.`patient_name` AS `patient_name`,`a`.`id_msf` AS `id_msf`,`a`.`id_handset` AS `id_handset`,`a`.`id_msf_state` AS `id_msf_state`,`a`.`s0_t0` AS `s0_t0`,`a`.`s0_t1` AS `s0_t1`,`a`.`s1_t0` AS `s1_t0`,`a`.`s1_t1` AS `s1_t1`,`a`.`s2_t0` AS `s2_t0`,`a`.`s2_t1` AS `s2_t1`,(((`a`.`s0_t1` - `b`.`t0`) / 1000) DIV 1) AS `s0_elapsed`,(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000) DIV 1) AS `s1_elapsed`,(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000) DIV 1) AS `s2_elapsed`,sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) AS `s0_elapsed_fmt`,sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) AS `s1_elapsed_fmt`,sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) AS `s2_elapsed_fmt`,date_format(from_unixtime((`a`.`s0_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s0_date`,date_format(from_unixtime((`a`.`s1_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s1_date`,date_format(from_unixtime((`a`.`s2_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s2_date`,`b`.`t0` AS `t0`,date_format(from_unixtime((`b`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,`b`.`id_transport_type` AS `id_transport_type`,`c`.`transport_type` AS `transport_type`,`b`.`id_transport_reason` AS `id_transport_reason`,`d`.`transport_reason` AS `transport_reason`,`e`.`id_building` AS `id_building0`,`e`.`building` AS `building0`,`e`.`id_wing` AS `id_wing0`,`e`.`wing` AS `wing0`,`e`.`room` AS `room0`,`e`.`bed` AS `bed0`,`f`.`id_building` AS `id_building1`,`f`.`building` AS `building1`,`f`.`id_wing` AS `id_wing1`,`f`.`wing` AS `wing1`,`f`.`room` AS `room1`,`f`.`bed` AS `bed1`,`g`.`msf_state` AS `msf_state`,`h`.`handset` AS `handset`,`h`.`address` AS `address`,concat(ifnull(`i`.`username`,`h`.`handset`),' [',`g`.`msf_state`,' ',convert((case when (`a`.`id_msf_state` = 1) then sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) when (`a`.`id_msf_state` = 2) then sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) when (`a`.`id_msf_state` = 3) then sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) else '' end) using latin1),']') AS `result`,`i`.`id_handset_login` AS `id_handset_login`,`i`.`handset_login` AS `handset_login`,`i`.`username` AS `username` from ((((((((`msf_log` `a` join `transports` `b` on((`a`.`id_transport` = `b`.`id_transport`))) join `transport_types` `c` on((`b`.`id_transport_type` = `c`.`id_transport_type`))) join `transport_reasons` `d` on((`b`.`id_transport_reason` = `b`.`id_transport_reason`))) join `view_beds` `e` on((`b`.`id_bed0` = `e`.`id_bed`))) join `view_beds` `f` on((`b`.`id_bed1` = `f`.`id_bed`))) join `msf_states` `g` on((`a`.`id_msf_state` = `g`.`id_msf_state`))) join `handsets` `h` on((`a`.`id_handset` = `h`.`id_handset`))) left join `handset_logins` `i` on((`a`.`id_handset_login` = `i`.`id_handset_login`)));
drop view view_handsets;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_handsets` AS select `a`.`id_handset` AS `id_handset`,`a`.`address` AS `address`,`a`.`handset` AS `handset`,concat(`a`.`handset`,' (',`a`.`address`,')') AS `handset_desc`,`a`.`alarm_battery_level` AS `alarm_battery_level`,`a`.`alarm_signal_errors` AS `alarm_signal_errors`,`a`.`check_interval` AS `check_interval`,`a`.`id_msf_alarm_setup` AS `id_msf_alarm_setup`,`a`.`check_time` AS `check_time`,date_format(from_unixtime(((`a`.`check_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `check_date`,concat('',sec_to_time((unix_timestamp(now()) - ((`a`.`check_time` / 1000) DIV 1)))) AS `check_elapsed`,`a`.`battery` AS `battery`,`a`.`charging` AS `charging`,`a`.`rpn0` AS `rpn0`,`a`.`rssi0` AS `rssi0`,`a`.`rpn1` AS `rpn1`,`a`.`rssi1` AS `rssi1`,`a`.`rpn2` AS `rpn2`,`a`.`rssi2` AS `rssi2`,`a`.`rpn3` AS `rpn3`,`a`.`rssi3` AS `rssi3`,`a`.`rpn4` AS `rpn4`,`a`.`rssi4` AS `rssi4`,group_concat(`c`.`broadcast_group` order by `c`.`broadcast_group` ASC separator ',') AS `group_list`,group_concat(`c`.`id_broadcast_group` order by `c`.`id_broadcast_group` ASC separator ',') AS `group_ids`,`a`.`login_time` AS `login_time`,date_format(from_unixtime(((`a`.`login_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `login_date`,`d`.`id_handset_login` AS `id_handset_login`,`d`.`handset_login` AS `handset_login`,`d`.`username` AS `username` from (((`handsets` `a` left join `handset_groups` `b` on((`a`.`id_handset` = `b`.`id_handset`))) left join `broadcast_groups` `c` on((`b`.`id_broadcast_group` = `c`.`id_broadcast_group`))) left join `handset_logins` `d` on((`a`.`id_handset_login` = `d`.`id_handset_login`))) group by `a`.`id_handset`;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_handset_logins` AS select `a`.`id_handset_login` AS `id_handset_login`,`a`.`id_broadcast_group` AS `id_broadcast_group`,`a`.`handset_login` AS `handset_login`,`a`.`username` AS `username`,`b`.`broadcast_group` AS `broadcast_group` from (`handset_logins` `a` left join `broadcast_groups` `b` on((`a`.`id_broadcast_group` = `b`.`id_broadcast_group`)));

CREATE TABLE `text_applications` (
  `id_text_application` INT NOT NULL AUTO_INCREMENT,
  `text_application` VARCHAR(45) NOT NULL,
  PRIMARY KEY (`id_text_application`),
  UNIQUE INDEX `text_application_UNIQUE` (`text_application` ASC));
INSERT INTO `text_applications` (`text_application`) VALUES ('Consulta eventos');
INSERT INTO `text_applications` (`text_application`) VALUES ('Login ramal');

ALTER TABLE `text_calls` 
ADD COLUMN `id_text_application` INT NULL AFTER `id_text_call`,
ADD INDEX `fk_text_calls_1_idx` (`id_text_application` ASC);
ALTER TABLE `text_calls` 
ADD CONSTRAINT `fk_text_calls_1`
  FOREIGN KEY (`id_text_application`)
  REFERENCES `text_applications` (`id_text_application`)
  ON DELETE CASCADE
  ON UPDATE CASCADE;

UPDATE text_calls SET id_text_application=1;

ALTER TABLE `text_calls` 
DROP FOREIGN KEY `fk_text_calls_1`;
ALTER TABLE `text_calls` 
CHANGE COLUMN `id_text_application` `id_text_application` INT(11) NOT NULL ;
ALTER TABLE `text_calls` 
ADD CONSTRAINT `fk_text_calls_1`
  FOREIGN KEY (`id_text_application`)
  REFERENCES `text_applications` (`id_text_application`)
  ON DELETE CASCADE
  ON UPDATE CASCADE;

# ------------------------------
# --- Transporte atualização ---
# ------------------------------
ALTER TABLE `transports` 
ADD INDEX `index11` (`t0` ASC);

ALTER TABLE `transports` 
ADD COLUMN `requester_name` VARCHAR(45) NULL AFTER `cancel_reason`;

drop view view_handsets;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_handsets` AS select `a`.`id_handset` AS `id_handset`,`a`.`address` AS `address`,`a`.`handset` AS `handset`,concat(`a`.`handset`,' (',`a`.`address`,')') AS `handset_desc`,`a`.`alarm_battery_level` AS `alarm_battery_level`,`a`.`alarm_signal_errors` AS `alarm_signal_errors`,`a`.`check_interval` AS `check_interval`,`a`.`id_msf_alarm_setup` AS `id_msf_alarm_setup`,`a`.`check_time` AS `check_time`,date_format(from_unixtime(((`a`.`check_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `check_date`,concat('',sec_to_time((unix_timestamp(now()) - ((`a`.`check_time` / 1000) DIV 1)))) AS `check_elapsed`,`a`.`battery` AS `battery`,`a`.`charging` AS `charging`,`a`.`rpn0` AS `rpn0`,`a`.`rssi0` AS `rssi0`,`a`.`rpn1` AS `rpn1`,`a`.`rssi1` AS `rssi1`,`a`.`rpn2` AS `rpn2`,`a`.`rssi2` AS `rssi2`,`a`.`rpn3` AS `rpn3`,`a`.`rssi3` AS `rssi3`,`a`.`rpn4` AS `rpn4`,`a`.`rssi4` AS `rssi4`,group_concat(`c`.`broadcast_group` order by `c`.`broadcast_group` ASC separator ',') AS `group_list`,group_concat(`c`.`id_broadcast_group` order by `c`.`id_broadcast_group` ASC separator ',') AS `group_ids`,sum(`c`.`transport`) AS `transport`,`a`.`login_time` AS `login_time`,date_format(from_unixtime(((`a`.`login_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `login_date`,`d`.`id_handset_login` AS `id_handset_login`,`d`.`handset_login` AS `handset_login`,`d`.`username` AS `username` from (((`handsets` `a` left join `handset_groups` `b` on((`a`.`id_handset` = `b`.`id_handset`))) left join `broadcast_groups` `c` on((`b`.`id_broadcast_group` = `c`.`id_broadcast_group`))) left join `handset_logins` `d` on((`a`.`id_handset_login` = `d`.`id_handset_login`))) group by `a`.`id_handset`;
drop view view_msf_log2;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_msf_log2` AS select `a`.`id_msf_log` AS `id_msf_log`,`a`.`id_transport` AS `id_transport`,`b`.`id_patient` AS `id_patient`,`b`.`patient_name` AS `patient_name`,`b`.`requester_name` AS `requester_name`,`a`.`id_msf` AS `id_msf`,`a`.`id_handset` AS `id_handset`,`a`.`id_msf_state` AS `id_msf_state`,`a`.`s0_t0` AS `s0_t0`,`a`.`s0_t1` AS `s0_t1`,`a`.`s1_t0` AS `s1_t0`,`a`.`s1_t1` AS `s1_t1`,`a`.`s2_t0` AS `s2_t0`,`a`.`s2_t1` AS `s2_t1`,(((`a`.`s0_t1` - `b`.`t0`) / 1000) DIV 1) AS `s0_elapsed`,(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000) DIV 1) AS `s1_elapsed`,(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000) DIV 1) AS `s2_elapsed`,sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) AS `s0_elapsed_fmt`,sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) AS `s1_elapsed_fmt`,sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) AS `s2_elapsed_fmt`,date_format(from_unixtime((`a`.`s0_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s0_date`,date_format(from_unixtime((`a`.`s1_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s1_date`,date_format(from_unixtime((`a`.`s2_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s2_date`,`b`.`t0` AS `t0`,date_format(from_unixtime((`b`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,`b`.`id_transport_type` AS `id_transport_type`,`c`.`transport_type` AS `transport_type`,`b`.`id_transport_reason` AS `id_transport_reason`,`d`.`transport_reason` AS `transport_reason`,`e`.`id_building` AS `id_building0`,`e`.`building` AS `building0`,`e`.`id_wing` AS `id_wing0`,`e`.`wing` AS `wing0`,`e`.`room` AS `room0`,`e`.`bed` AS `bed0`,`f`.`id_building` AS `id_building1`,`f`.`building` AS `building1`,`f`.`id_wing` AS `id_wing1`,`f`.`wing` AS `wing1`,`f`.`room` AS `room1`,`f`.`bed` AS `bed1`,`g`.`msf_state` AS `msf_state`,`h`.`handset` AS `handset`,`h`.`address` AS `address`,concat(ifnull(`i`.`username`,`h`.`handset`),' [',`g`.`msf_state`,' ',convert((case when (`a`.`id_msf_state` = 1) then sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) when (`a`.`id_msf_state` = 2) then sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) when (`a`.`id_msf_state` = 3) then sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) else '' end) using latin1),']') AS `result`,`i`.`id_handset_login` AS `id_handset_login`,`i`.`handset_login` AS `handset_login`,`i`.`username` AS `username` from ((((((((`msf_log` `a` join `transports` `b` on((`a`.`id_transport` = `b`.`id_transport`))) join `transport_types` `c` on((`b`.`id_transport_type` = `c`.`id_transport_type`))) join `transport_reasons` `d` on((`b`.`id_transport_reason` = `d`.`id_transport_reason`))) join `view_beds` `e` on((`b`.`id_bed0` = `e`.`id_bed`))) join `view_beds` `f` on((`b`.`id_bed1` = `f`.`id_bed`))) join `msf_states` `g` on((`a`.`id_msf_state` = `g`.`id_msf_state`))) join `handsets` `h` on((`a`.`id_handset` = `h`.`id_handset`))) left join `handset_logins` `i` on((`a`.`id_handset_login` = `i`.`id_handset_login`)));
drop view view_transports;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_transports` AS select `a`.`id_transport` AS `id_transport`,`a`.`id_patient` AS `id_patient`,`a`.`patient_name` AS `patient_name`,`a`.`requester_name` AS `requester_name`,`b`.`transport_type` AS `transport_type`,`c`.`transport_reason` AS `transport_reason`,`a`.`id_transport_type` AS `id_transport_type`,`a`.`id_transport_reason` AS `id_transport_reason`,`a`.`t0` AS `t0`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t0_event_source` = `event_sources`.`id_event_source`)) AS `t0_event_source`,`a`.`t0_event_source` AS `id_t0_event_source`,`a`.`t0_event_data` AS `t0_event_data`,`a`.`t1` AS `t1`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t1_event_source` = `event_sources`.`id_event_source`)) AS `t1_event_source`,`a`.`t1_event_source` AS `id_t1_event_source`,`a`.`t1_event_data` AS `t1_event_data`,`a`.`t2` AS `t2`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t2_event_source` = `event_sources`.`id_event_source`)) AS `t2_event_source`,`a`.`t2_event_source` AS `id_t2_event_source`,`a`.`t2_event_data` AS `t2_event_data`,`a`.`t3` AS `t3`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t3_event_source` = `event_sources`.`id_event_source`)) AS `t3_event_source`,`a`.`t3_event_source` AS `id_t3_event_source`,`a`.`t3_event_data` AS `t3_event_data`,`a`.`cancel_reason` AS `cancel_reason`,(select `msf_log`.`id_msf` from `msf_log` where (`msf_log`.`id_transport` = `a`.`id_transport`) limit 1) AS `id_msf`,`e`.`id_building` AS `id_building0`,`e`.`building` AS `building0`,`e`.`id_wing` AS `id_wing0`,`e`.`wing` AS `wing0`,`e`.`room` AS `room0`,`e`.`bed` AS `bed0`,`f`.`id_building` AS `id_building1`,`f`.`building` AS `building1`,`f`.`id_wing` AS `id_wing1`,`f`.`wing` AS `wing1`,`f`.`room` AS `room1`,`f`.`bed` AS `bed1`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`a`.`t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t1_date`,date_format(from_unixtime((`a`.`t2` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t2_date`,date_format(from_unixtime((`a`.`t3` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t3_date`,`a`.`accept_time` AS `accept_time`,`a`.`response_time` AS `response_time`,`a`.`activity_time` AS `activity_time`,`a`.`total_time` AS `total_time`,concat('',sec_to_time(`a`.`accept_time`)) AS `accept`,concat('',sec_to_time(`a`.`response_time`)) AS `response`,concat('',sec_to_time(`a`.`activity_time`)) AS `activity`,concat('',sec_to_time(`a`.`total_time`)) AS `total`,group_concat(`d`.`result` order by `d`.`result` ASC separator ',') AS `handset_attendances` from (((((`transports` `a` join `transport_types` `b` on((`a`.`id_transport_type` = `b`.`id_transport_type`))) join `transport_reasons` `c` on((`a`.`id_transport_reason` = `c`.`id_transport_reason`))) left join `view_msf_log2` `d` on((`a`.`id_transport` = `d`.`id_transport`))) join `view_beds` `e` on((`a`.`id_bed0` = `e`.`id_bed`))) join `view_beds` `f` on((`a`.`id_bed1` = `f`.`id_bed`))) group by `a`.`id_transport`;

# --------------------------
# --- Broadcast de áudio ---
# --------------------------
INSERT INTO `alarm_types` (`id_alarm_type`, `alarm_type`) VALUES ('20', 'FreeSWITCH: conexão');

# --------------------------
# --- Usuário Transporte ---
# --------------------------
INSERT INTO user_rights (id_user_rights, user_rights) VALUES (5, 'Transporte');

# ------------------------------
# --- Transporte data branco ---
# ------------------------------
ALTER TABLE `transports` 
CHANGE COLUMN `patient_birthdate` `patient_birthdate` DATE NULL ;

# --------------------------------------------------------------------------------------------
# --- Múltiplos grupos de transporte / adicionar transportador / solicitação de transporte ---
# --------------------------------------------------------------------------------------------
drop view view_handsets;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_handsets` AS select `a`.`id_handset` AS `id_handset`,`a`.`address` AS `address`,`a`.`handset` AS `handset`,concat(`a`.`handset`,' (',`a`.`address`,')') AS `handset_desc`,`a`.`alarm_battery_level` AS `alarm_battery_level`,`a`.`alarm_signal_errors` AS `alarm_signal_errors`,`a`.`check_interval` AS `check_interval`,`a`.`id_msf_alarm_setup` AS `id_msf_alarm_setup`,`a`.`check_time` AS `check_time`,date_format(from_unixtime(((`a`.`check_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `check_date`,concat('',sec_to_time((unix_timestamp(now()) - ((`a`.`check_time` / 1000) DIV 1)))) AS `check_elapsed`,`a`.`battery` AS `battery`,`a`.`charging` AS `charging`,`a`.`rpn0` AS `rpn0`,`a`.`rssi0` AS `rssi0`,`a`.`rpn1` AS `rpn1`,`a`.`rssi1` AS `rssi1`,`a`.`rpn2` AS `rpn2`,`a`.`rssi2` AS `rssi2`,`a`.`rpn3` AS `rpn3`,`a`.`rssi3` AS `rssi3`,`a`.`rpn4` AS `rpn4`,`a`.`rssi4` AS `rssi4`,group_concat(`c`.`broadcast_group` order by `c`.`broadcast_group` ASC separator ',') AS `group_list`,group_concat(`c`.`id_broadcast_group` order by `c`.`broadcast_group` ASC separator ',') AS `group_ids`,group_concat(if(`c`.`transport`,'1','0') order by `c`.`broadcast_group` ASC separator ',') AS `group_transports`,`a`.`login_time` AS `login_time`,date_format(from_unixtime(((`a`.`login_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `login_date`,`d`.`id_handset_login` AS `id_handset_login`,`d`.`handset_login` AS `handset_login`,`d`.`username` AS `username` from (((`handsets` `a` left join `handset_groups` `b` on((`a`.`id_handset` = `b`.`id_handset`))) left join `broadcast_groups` `c` on((`b`.`id_broadcast_group` = `c`.`id_broadcast_group`))) left join `handset_logins` `d` on((`a`.`id_handset_login` = `d`.`id_handset_login`))) group by `a`.`id_handset`;
ALTER TABLE `broadcast_groups` 
DROP INDEX `transport_UNIQUE`;
UPDATE broadcast_groups SET transport=FALSE WHERE ISNULL(transport);
ALTER TABLE `broadcast_groups` 
CHANGE COLUMN `transport` `transport` BIT(1) NOT NULL ;
INSERT INTO user_rights (id_user_rights, user_rights) VALUES (6, 'Solicitação transporte');
ALTER TABLE `transports` 
ADD COLUMN `t4_event_source` INT NULL AFTER `t3_event_data`,
ADD COLUMN `t4_event_data` VARCHAR(45) NULL AFTER `t4_event_source`,
ADD COLUMN `t4` BIGINT NULL AFTER `t3`,
ADD COLUMN `allocation_time` INT NULL AFTER `t4`,
ADD INDEX `fk_transports_9_idx` (`t4_event_source` ASC);
ALTER TABLE `transports` 
ADD CONSTRAINT `fk_transports_9`
  FOREIGN KEY (`t4_event_source`)
  REFERENCES `event_sources` (`id_event_source`)
  ON DELETE CASCADE
  ON UPDATE CASCADE;
UPDATE transports SET
t4=t3, t4_event_source=t3_event_source, t4_event_data=t3_event_data,
t3=t2, t3_event_source=t2_event_source, t3_event_data=t2_event_data,
t2=t1, t2_event_source=t1_event_source, t2_event_data=t1_event_data,
t1=t0, t1_event_source=t0_event_source, t1_event_data=t0_event_data, 
allocation_time=0;
drop view view_transports;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_transports` AS select `a`.`id_transport` AS `id_transport`,`a`.`id_patient` AS `id_patient`,`a`.`patient_name` AS `patient_name`,`a`.`requester_name` AS `requester_name`,`b`.`transport_type` AS `transport_type`,`c`.`transport_reason` AS `transport_reason`,`a`.`id_transport_type` AS `id_transport_type`,`a`.`id_transport_reason` AS `id_transport_reason`,`a`.`t0` AS `t0`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t0_event_source` = `event_sources`.`id_event_source`)) AS `t0_event_source`,`a`.`t0_event_source` AS `id_t0_event_source`,`a`.`t0_event_data` AS `t0_event_data`,`a`.`t1` AS `t1`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t1_event_source` = `event_sources`.`id_event_source`)) AS `t1_event_source`,`a`.`t1_event_source` AS `id_t1_event_source`,`a`.`t1_event_data` AS `t1_event_data`,`a`.`t2` AS `t2`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t2_event_source` = `event_sources`.`id_event_source`)) AS `t2_event_source`,`a`.`t2_event_source` AS `id_t2_event_source`,`a`.`t2_event_data` AS `t2_event_data`,`a`.`t3` AS `t3`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t3_event_source` = `event_sources`.`id_event_source`)) AS `t3_event_source`,`a`.`t3_event_source` AS `id_t3_event_source`,`a`.`t3_event_data` AS `t3_event_data`,`a`.`t4` AS `t4`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t4_event_source` = `event_sources`.`id_event_source`)) AS `t4_event_source`,`a`.`t4_event_source` AS `id_t4_event_source`,`a`.`t4_event_data` AS `t4_event_data`,`a`.`cancel_reason` AS `cancel_reason`,(select `msf_log`.`id_msf` from `msf_log` where (`msf_log`.`id_transport` = `a`.`id_transport`) limit 1) AS `id_msf`,`e`.`id_building` AS `id_building0`,`e`.`building` AS `building0`,`e`.`id_wing` AS `id_wing0`,`e`.`wing` AS `wing0`,`e`.`room` AS `room0`,`e`.`bed` AS `bed0`,`f`.`id_building` AS `id_building1`,`f`.`building` AS `building1`,`f`.`id_wing` AS `id_wing1`,`f`.`wing` AS `wing1`,`f`.`room` AS `room1`,`f`.`bed` AS `bed1`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`a`.`t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t1_date`,date_format(from_unixtime((`a`.`t2` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t2_date`,date_format(from_unixtime((`a`.`t3` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t3_date`,date_format(from_unixtime((`a`.`t4` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t4_date`,`a`.`allocation_time` AS `allocation_time`,`a`.`accept_time` AS `accept_time`,`a`.`response_time` AS `response_time`,`a`.`activity_time` AS `activity_time`,`a`.`total_time` AS `total_time`,concat('',sec_to_time(`a`.`allocation_time`)) AS `allocation`,concat('',sec_to_time(`a`.`accept_time`)) AS `accept`,concat('',sec_to_time(`a`.`response_time`)) AS `response`,concat('',sec_to_time(`a`.`activity_time`)) AS `activity`,concat('',sec_to_time(`a`.`total_time`)) AS `total`,group_concat(`d`.`result` order by `d`.`result` ASC separator ',') AS `handset_attendances` from (((((`transports` `a` join `transport_types` `b` on((`a`.`id_transport_type` = `b`.`id_transport_type`))) join `transport_reasons` `c` on((`a`.`id_transport_reason` = `c`.`id_transport_reason`))) left join `view_msf_log2` `d` on((`a`.`id_transport` = `d`.`id_transport`))) join `view_beds` `e` on((`a`.`id_bed0` = `e`.`id_bed`))) join `view_beds` `f` on((`a`.`id_bed1` = `f`.`id_bed`))) group by `a`.`id_transport`;

# --------------------------------------------------------------------------
# --- Novos relatórios de transporte / Organização dos leitos em setores ---
# --------------------------------------------------------------------------
CREATE TABLE `sectors` (
  `id_sector` INT NOT NULL AUTO_INCREMENT,
  `sector` VARCHAR(128) NOT NULL,
  PRIMARY KEY (`id_sector`),
  UNIQUE INDEX `sector_UNIQUE` (`sector` ASC));

ALTER TABLE `beds` 
ADD COLUMN `id_sector` INT DEFAULT NULL,
ADD INDEX `fk_beds_sectors_idx` (`id_sector` ASC);
  
ALTER TABLE `beds` 
ADD CONSTRAINT `fk_beds_sectors`
 FOREIGN KEY (`id_sector`)
 REFERENCES `sectors` (`id_sector`)
 ON DELETE SET NULL
 ON UPDATE CASCADE;

drop view view_beds;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_beds` AS select `c`.`id_building` AS `id_building`,`c`.`building` AS `building`,`c`.`id_wing` AS `id_wing`,`c`.`wing` AS `wing`,`a`.`id_room` AS `id_room`,`b`.`room` AS `room`,`a`.`id_bed` AS `id_bed`,`a`.`bed` AS `bed`,`a`.`id_sector` AS `id_sector`,`d`.`sector` AS `sector`,`c`.`r4` AS `r4_wing`,`b`.`r4` AS `r4_room`,`a`.`r4` AS `r4`,`a`.`id_mv_bed` AS `id_mv_bed`,`a`.`extension` AS `extension`,`a`.`hl7` AS `hl7`,`a`.`id_reader` AS `id_reader`,(select group_concat(concat(`e`.`event_type`,':',`r`.`tap_rule`) order by `e`.`event_type` ASC separator ',') from ((`bed_tap_actions` `x` left join `event_types` `e` on((`e`.`id_event_type` = `x`.`id_event_type`))) left join `tap_rules` `r` on((`r`.`id_tap_rule` = `x`.`id_tap_rule`))) where (`x`.`id_bed` = `a`.`id_bed`) group by `x`.`id_bed`) AS `tap_actions`,(select group_concat(concat(`e`.`event_type`,':',`m`.`msf_rrt_setup`) order by `e`.`event_type` ASC separator ',') from ((`bed_msf_actions` `x` left join `event_types` `e` on((`e`.`id_event_type` = `x`.`id_event_type`))) left join `msf_rrt_setup` `m` on((`m`.`id_msf_rrt_setup` = `x`.`id_msf_rrt_setup`))) where (`x`.`id_bed` = `a`.`id_bed`) group by `x`.`id_bed`) AS `msf_actions` from (((`beds` `a` join `rooms` `b` on((`a`.`id_room` = `b`.`id_room`))) join `view_wings` `c` on((`b`.`id_wing` = `c`.`id_wing`))) left join `sectors` `d` on((`a`.`id_sector` = `d`.`id_sector`)));
drop view view_msf_log2;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_msf_log2` AS select `a`.`id_msf_log` AS `id_msf_log`,`a`.`id_transport` AS `id_transport`,`b`.`id_patient` AS `id_patient`,`b`.`patient_name` AS `patient_name`,`b`.`requester_name` AS `requester_name`,`a`.`id_msf` AS `id_msf`,`a`.`id_handset` AS `id_handset`,`a`.`id_msf_state` AS `id_msf_state`,`a`.`s0_t0` AS `s0_t0`,`a`.`s0_t1` AS `s0_t1`,`a`.`s1_t0` AS `s1_t0`,`a`.`s1_t1` AS `s1_t1`,`a`.`s2_t0` AS `s2_t0`,`a`.`s2_t1` AS `s2_t1`,(((`a`.`s0_t1` - `b`.`t0`) / 1000) DIV 1) AS `s0_elapsed`,(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000) DIV 1) AS `s1_elapsed`,(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000) DIV 1) AS `s2_elapsed`,sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) AS `s0_elapsed_fmt`,sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) AS `s1_elapsed_fmt`,sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) AS `s2_elapsed_fmt`,date_format(from_unixtime((`a`.`s0_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s0_date`,date_format(from_unixtime((`a`.`s1_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s1_date`,date_format(from_unixtime((`a`.`s2_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s2_date`,`b`.`t0` AS `t0`,date_format(from_unixtime((`b`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`b`.`t0` / 1000)),'%H:%i:%s') AS `t0_time`,if((date_format(from_unixtime((`b`.`t0` / 1000)),'%H:%i:%s') between '07:00:00' and '18:59:59'),0,1) AS `shift`,`b`.`id_transport_type` AS `id_transport_type`,`c`.`transport_type` AS `transport_type`,`b`.`id_transport_reason` AS `id_transport_reason`,`d`.`transport_reason` AS `transport_reason`,`e`.`id_building` AS `id_building0`,`e`.`building` AS `building0`,`e`.`id_wing` AS `id_wing0`,`e`.`wing` AS `wing0`,`e`.`room` AS `room0`,`e`.`bed` AS `bed0`,`e`.`sector` AS `sector0`,`e`.`id_sector` AS `id_sector0`,`f`.`id_building` AS `id_building1`,`f`.`building` AS `building1`,`f`.`id_wing` AS `id_wing1`,`f`.`wing` AS `wing1`,`f`.`room` AS `room1`,`f`.`bed` AS `bed1`,`f`.`sector` AS `sector1`,`f`.`id_sector` AS `id_sector1`,`g`.`msf_state` AS `msf_state`,`h`.`handset` AS `handset`,`h`.`address` AS `address`,concat(`h`.`address`,' (',ifnull(`i`.`username`,`h`.`handset`),')') AS `handset_result`,concat(ifnull(`i`.`username`,`h`.`handset`),' [',`g`.`msf_state`,' ',convert((case when (`a`.`id_msf_state` = 1) then sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) when (`a`.`id_msf_state` = 2) then sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) when (`a`.`id_msf_state` = 3) then sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) else '' end) using latin1),']') AS `result`,`i`.`id_handset_login` AS `id_handset_login`,`i`.`handset_login` AS `handset_login`,`i`.`username` AS `username`,if(((`b`.`t4_event_source` = 6) or ((`b`.`t4_event_source` = 4) and isnull(`b`.`cancel_reason`))),TRUE,FALSE) AS `transport_finished` from ((((((((`msf_log` `a` join `transports` `b` on((`a`.`id_transport` = `b`.`id_transport`))) join `transport_types` `c` on((`b`.`id_transport_type` = `c`.`id_transport_type`))) join `transport_reasons` `d` on((`b`.`id_transport_reason` = `d`.`id_transport_reason`))) join `view_beds` `e` on((`b`.`id_bed0` = `e`.`id_bed`))) join `view_beds` `f` on((`b`.`id_bed1` = `f`.`id_bed`))) join `msf_states` `g` on((`a`.`id_msf_state` = `g`.`id_msf_state`))) join `handsets` `h` on((`a`.`id_handset` = `h`.`id_handset`))) left join `handset_logins` `i` on((`a`.`id_handset_login` = `i`.`id_handset_login`)));
drop view view_transports;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_transports` AS select `a`.`id_transport` AS `id_transport`,`a`.`id_patient` AS `id_patient`,`a`.`patient_name` AS `patient_name`,`a`.`requester_name` AS `requester_name`,`b`.`transport_type` AS `transport_type`,`c`.`transport_reason` AS `transport_reason`,`a`.`id_transport_type` AS `id_transport_type`,`a`.`id_transport_reason` AS `id_transport_reason`,`a`.`t0` AS `t0`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t0_event_source` = `event_sources`.`id_event_source`)) AS `t0_event_source`,`a`.`t0_event_source` AS `id_t0_event_source`,`a`.`t0_event_data` AS `t0_event_data`,`a`.`t1` AS `t1`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t1_event_source` = `event_sources`.`id_event_source`)) AS `t1_event_source`,`a`.`t1_event_source` AS `id_t1_event_source`,`a`.`t1_event_data` AS `t1_event_data`,`a`.`t2` AS `t2`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t2_event_source` = `event_sources`.`id_event_source`)) AS `t2_event_source`,`a`.`t2_event_source` AS `id_t2_event_source`,`a`.`t2_event_data` AS `t2_event_data`,`a`.`t3` AS `t3`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t3_event_source` = `event_sources`.`id_event_source`)) AS `t3_event_source`,`a`.`t3_event_source` AS `id_t3_event_source`,`a`.`t3_event_data` AS `t3_event_data`,`a`.`t4` AS `t4`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t4_event_source` = `event_sources`.`id_event_source`)) AS `t4_event_source`,`a`.`t4_event_source` AS `id_t4_event_source`,`a`.`t4_event_data` AS `t4_event_data`,`a`.`cancel_reason` AS `cancel_reason`,(select `msf_log`.`id_msf` from `msf_log` where (`msf_log`.`id_transport` = `a`.`id_transport`) limit 1) AS `id_msf`,`e`.`id_building` AS `id_building0`,`e`.`building` AS `building0`,`e`.`id_wing` AS `id_wing0`,`e`.`wing` AS `wing0`,`e`.`room` AS `room0`,`e`.`bed` AS `bed0`,`e`.`id_sector` AS `id_sector0`,`e`.`sector` AS `sector0`,`f`.`id_building` AS `id_building1`,`f`.`building` AS `building1`,`f`.`id_wing` AS `id_wing1`,`f`.`wing` AS `wing1`,`f`.`room` AS `room1`,`f`.`bed` AS `bed1`,`f`.`id_sector` AS `id_sector1`,`f`.`sector` AS `sector1`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`a`.`t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t1_date`,date_format(from_unixtime((`a`.`t2` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t2_date`,date_format(from_unixtime((`a`.`t3` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t3_date`,date_format(from_unixtime((`a`.`t4` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t4_date`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y') AS `t0_day`,date_format(from_unixtime((`a`.`t0` / 1000)),'%H:%i:%s') AS `t0_time`,if((date_format(from_unixtime((`a`.`t0` / 1000)),'%H:%i:%s') between '07:00:00' and '18:59:59'),0,1) AS `shift`,`a`.`allocation_time` AS `allocation_time`,`a`.`accept_time` AS `accept_time`,`a`.`response_time` AS `response_time`,`a`.`activity_time` AS `activity_time`,`a`.`total_time` AS `total_time`,concat('',sec_to_time(`a`.`allocation_time`)) AS `allocation`,concat('',sec_to_time(`a`.`accept_time`)) AS `accept`,concat('',sec_to_time(`a`.`response_time`)) AS `response`,concat('',sec_to_time(`a`.`activity_time`)) AS `activity`,concat('',sec_to_time(`a`.`total_time`)) AS `total`,group_concat(`d`.`handset_result` order by `d`.`result` ASC separator ',') AS `handsets`,group_concat(`d`.`result` order by `d`.`result` ASC separator ',') AS `handset_attendances` from (((((`transports` `a` join `transport_types` `b` on((`a`.`id_transport_type` = `b`.`id_transport_type`))) join `transport_reasons` `c` on((`a`.`id_transport_reason` = `c`.`id_transport_reason`))) left join `view_msf_log2` `d` on((`a`.`id_transport` = `d`.`id_transport`))) join `view_beds` `e` on((`a`.`id_bed0` = `e`.`id_bed`))) join `view_beds` `f` on((`a`.`id_bed1` = `f`.`id_bed`))) group by `a`.`id_transport`;
drop view view_handset_logins;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_handset_logins` AS select `a`.`id_handset_login` AS `id_handset_login`,`a`.`id_broadcast_group` AS `id_broadcast_group`,`a`.`handset_login` AS `handset_login`,`a`.`username` AS `username`,`b`.`broadcast_group` AS `broadcast_group`,`b`.`transport` AS `transport` from (`handset_logins` `a` left join `broadcast_groups` `b` on((`a`.`id_broadcast_group` = `b`.`id_broadcast_group`)));
drop view view_handsets;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_handsets` AS select `a`.`id_handset` AS `id_handset`,`a`.`address` AS `address`,`a`.`handset` AS `handset`,concat(`a`.`handset`,' (',`a`.`address`,')') AS `handset_desc`,`a`.`alarm_battery_level` AS `alarm_battery_level`,`a`.`alarm_signal_errors` AS `alarm_signal_errors`,`a`.`check_interval` AS `check_interval`,`a`.`id_msf_alarm_setup` AS `id_msf_alarm_setup`,`a`.`check_time` AS `check_time`,date_format(from_unixtime(((`a`.`check_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `check_date`,concat('',sec_to_time((unix_timestamp(now()) - ((`a`.`check_time` / 1000) DIV 1)))) AS `check_elapsed`,`a`.`battery` AS `battery`,`a`.`charging` AS `charging`,`a`.`rpn0` AS `rpn0`,`a`.`rssi0` AS `rssi0`,`a`.`rpn1` AS `rpn1`,`a`.`rssi1` AS `rssi1`,`a`.`rpn2` AS `rpn2`,`a`.`rssi2` AS `rssi2`,`a`.`rpn3` AS `rpn3`,`a`.`rssi3` AS `rssi3`,`a`.`rpn4` AS `rpn4`,`a`.`rssi4` AS `rssi4`,group_concat(`c`.`broadcast_group` order by `c`.`broadcast_group` ASC separator ',') AS `group_list`,group_concat(`c`.`id_broadcast_group` order by `c`.`broadcast_group` ASC separator ',') AS `group_ids`,group_concat(`c`.`transport` order by `c`.`broadcast_group` ASC separator ',') AS `group_transports`,`a`.`login_time` AS `login_time`,if((sum(`c`.`transport`) > 0),TRUE,FALSE) AS `has_transport`,date_format(from_unixtime(((`a`.`login_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `login_date`,`d`.`id_handset_login` AS `id_handset_login`,`d`.`handset_login` AS `handset_login`,`d`.`username` AS `username` from (((`handsets` `a` left join `handset_groups` `b` on((`a`.`id_handset` = `b`.`id_handset`))) left join `broadcast_groups` `c` on((`b`.`id_broadcast_group` = `c`.`id_broadcast_group`))) left join `handset_logins` `d` on((`a`.`id_handset_login` = `d`.`id_handset_login`))) group by `a`.`id_handset`;

INSERT INTO `text_applications` (`id_text_application`, `text_application`) VALUES (3, 'Finalização de transporte');

# ---------------------------------
# --- Finalização Integração MV ---
# ---------------------------------
ALTER TABLE `services` 
ADD COLUMN `patient_name` VARCHAR(255),
ADD COLUMN `birth_date` DATE NULL,
ADD COLUMN `id_mv` VARCHAR(45) NULL,
add column `state` varchar(1) null,
add column `c_state` varchar(2) null,
add column `operations` varchar(64) null,
ADD COLUMN `last_id_mv` VARCHAR(45) NULL,
add column `last_state` varchar(1) null,
add column `last_c_state` varchar(2) null,
add column `last_operations` varchar(64) null;


ALTER TABLE `beds` 
ADD COLUMN `id_service` INT NULL AFTER `id_sector`,
ADD INDEX `fk_beds_services_idx` (`id_service` ASC);
ALTER TABLE `beds` 
ADD CONSTRAINT `fk_beds_services`
  FOREIGN KEY (`id_service`)
  REFERENCES `services` (`id_service`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;

DELIMITER $$
CREATE DEFINER=`root`@`localhost` PROCEDURE `createService`(mvId varchar(45), patientName varchar(255), birthDate date, bedId int)
BEGIN
	INSERT INTO services (start_epoch, id_mv, patient_name, birth_date) 
    VALUES (UNIX_TIMESTAMP() * 1000, mvId, patientName, birthDate);
    UPDATE beds SET id_service = LAST_INSERT_ID() WHERE id_bed=bedId;
	SELECT LAST_INSERT_ID() AS id_service;
END$$
DELIMITER ;

DELIMITER $$
CREATE DEFINER=`root`@`localhost` PROCEDURE `finishService`(serviceId int)
BEGIN
	UPDATE services SET end_epoch = UNIX_TIMESTAMP() * 1000 WHERE id_service=serviceId;
    UPDATE beds SET id_service=NULL WHERE id_service=serviceId;
END$$
DELIMITER ;

insert into mv_events (id_mv_event, mv_event) values (0, 'Internação');
update mv_events set id_mv_event = id_mv_event * 100 where id_mv_event > 4;
insert into mv_events (id_mv_event, mv_event) values (5, 'Para higienização');
update mv_events set id_mv_event = id_mv_event / 100 + 1 where id_mv_event > 5;
insert into mv_events (id_mv_event, mv_event) values (12, 'Transferência');
insert into mv_events (id_mv_event, mv_event) values (13, 'Cancelamento alta médica');
insert into mv_events (id_mv_event, mv_event) values (14, 'Cancelamento alta hospitalar');
insert into mv_events (id_mv_event, mv_event) values (15, 'Vago');
-- select * from mv_events order by id_mv_event;

drop view view_beds;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_beds` AS select `c`.`id_building` AS `id_building`,`c`.`building` AS `building`,`c`.`id_wing` AS `id_wing`,`c`.`wing` AS `wing`,`a`.`id_room` AS `id_room`,`b`.`room` AS `room`,`a`.`id_bed` AS `id_bed`,`a`.`bed` AS `bed`,`a`.`id_sector` AS `id_sector`,`d`.`sector` AS `sector`,`c`.`r4` AS `r4_wing`,`b`.`r4` AS `r4_room`,`a`.`r4` AS `r4`,`a`.`id_mv_bed` AS `id_mv_bed`,`a`.`extension` AS `extension`,`a`.`hl7` AS `hl7`,`a`.`id_reader` AS `id_reader`,`e`.`patient_name` AS `patient_name`,date_format(`e`.`birth_date`,'%d/%m/%Y') AS `birth_date`,`e`.`id_service` AS `id_service`,`e`.`id_mv` AS `id_mv`,`e`.`operations` AS `operations`,`e`.`state` AS `state`,`e`.`c_state` AS `c_state`,`e`.`last_id_mv` AS `last_id_mv`,`e`.`last_operations` AS `last_operations`,`e`.`last_state` AS `last_state`,`e`.`last_c_state` AS `last_c_state`,(select group_concat(concat(`e`.`event_type`,':',`r`.`tap_rule`) order by `e`.`event_type` ASC separator ',') from ((`bed_tap_actions` `x` left join `event_types` `e` on((`e`.`id_event_type` = `x`.`id_event_type`))) left join `tap_rules` `r` on((`r`.`id_tap_rule` = `x`.`id_tap_rule`))) where (`x`.`id_bed` = `a`.`id_bed`) group by `x`.`id_bed`) AS `tap_actions`,(select group_concat(concat(`e`.`event_type`,':',`m`.`msf_rrt_setup`) order by `e`.`event_type` ASC separator ',') from ((`bed_msf_actions` `x` left join `event_types` `e` on((`e`.`id_event_type` = `x`.`id_event_type`))) left join `msf_rrt_setup` `m` on((`m`.`id_msf_rrt_setup` = `x`.`id_msf_rrt_setup`))) where (`x`.`id_bed` = `a`.`id_bed`) group by `x`.`id_bed`) AS `msf_actions` from ((((`beds` `a` join `rooms` `b` on((`a`.`id_room` = `b`.`id_room`))) join `view_wings` `c` on((`b`.`id_wing` = `c`.`id_wing`))) left join `sectors` `d` on((`a`.`id_sector` = `d`.`id_sector`))) left join `services` `e` on((`a`.`id_service` = `e`.`id_service`)));

# -------------------------------------
# --- Novos clients via Web Sockets ---
# -------------------------------------
CREATE TABLE `user_beds` (
  `id_user_bed` int(11) NOT NULL AUTO_INCREMENT,
  `id_user` int(11) NOT NULL,
  `id_bed` int(11) NOT NULL,
  PRIMARY KEY (`id_user_bed`),
  UNIQUE KEY `UNIQUE` (`id_user`,`id_bed`),
  KEY `fk_user_beds_1_idx` (`id_user`),
  KEY `fk_user_beds_2_idx` (`id_bed`),
  CONSTRAINT `fk_user_beds_1` FOREIGN KEY (`id_user`) REFERENCES `users` (`id_user`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_user_beds_2` FOREIGN KEY (`id_bed`) REFERENCES `beds` (`id_bed`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;

drop view view_users;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_users` AS select `a`.`id_user` AS `id_user`,`a`.`id_user_rights` AS `id_user_rights`,`a`.`login` AS `login`,`a`.`md5_pwd` AS `md5_pwd`,`a`.`name` AS `name`,`b`.`user_rights` AS `user_rights`,group_concat(`d`.`event_category` order by `d`.`event_category` ASC separator ',') AS `event_categories`,group_concat(`d`.`id_event_category` order by `d`.`id_event_category` ASC separator ',') AS `id_event_categories`,group_concat(`e`.`id_bed` order by `e`.`id_bed` ASC separator ',') AS `id_beds` from ((((`users` `a` join `user_rights` `b` on((`a`.`id_user_rights` = `b`.`id_user_rights`))) left join `user_event_categories` `c` on((`a`.`id_user` = `c`.`id_user`))) left join `event_categories` `d` on((`c`.`id_event_category` = `d`.`id_event_category`))) left join `user_beds` `e` on((`a`.`id_user` = `e`.`id_user`))) group by `a`.`id_user`;


# --------------------------
# --- Novo evento: LIMPO ---
# --------------------------
update mv_events set id_mv_event=16 where id_mv_event=15;
insert into mv_events (id_mv_event, mv_event) values (15, 'Limpo');

ALTER TABLE `services` 
CHANGE COLUMN `operations` `operations` TEXT NULL DEFAULT NULL ,
CHANGE COLUMN `last_operations` `last_operations` TEXT NULL DEFAULT NULL ;

# --------------------------
# --- Marquee Controller ---
# --------------------------
CREATE TABLE `marquees` (
  `id_marquee` INT NOT NULL AUTO_INCREMENT,
  `marquee` VARCHAR(45) NULL,
  `settings` VARCHAR(256) NOT NULL,
  PRIMARY KEY (`id_marquee`),
  UNIQUE INDEX `marquee_UNIQUE` (`marquee` ASC));

INSERT INTO `alarm_types` (`id_alarm_type`, `alarm_type`) VALUES (21, "Rauland Marquee: conexão"), (22, 'Rauland Marquee: mensagem inválida');

UPDATE event_sources SET id_event_source = id_event_source * 10 WHERE id_event_source > 1;
update event_sources set event_source='Rauland TAP' where id_event_source=1;
insert into event_sources (id_event_source, event_source) values (2, 'Rauland MC');
update event_sources SET id_event_source=id_event_source/10+1 WHERE id_event_source > 10;

# -----------------------
# --- Yealink Console ---
# -----------------------
ALTER TABLE `wings` 
ADD COLUMN `r5_ext` VARCHAR(45) NULL AFTER `r4`,
ADD INDEX `idx_r5_ext` (`r5_ext` ASC);

ALTER TABLE `rooms` 
ADD COLUMN `r5_ext` VARCHAR(45) NULL AFTER `r4`,
ADD INDEX `idx_r5_ext` (`r5_ext` ASC);

ALTER TABLE `beds` 
ADD COLUMN `r5_ext` VARCHAR(45) NULL AFTER `r4`,
ADD INDEX `idx_r5_ext` (`r5_ext` ASC);

drop view view_wings;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_wings` AS select `a`.`id_wing` AS `id_wing`,`a`.`wing` AS `wing`,`a`.`r4` AS `r4`,`a`.`r5_ext` AS `r5_ext`,`a`.`id_building` AS `id_building`,`b`.`building` AS `building`,count(`d`.`id_bed`) AS `beds_count`,count(distinct `c`.`id_room`) AS `rooms_count` from (((`wings` `a` join `buildings` `b` on((`a`.`id_building` = `b`.`id_building`))) left join `rooms` `c` on((`a`.`id_wing` = `c`.`id_wing`))) left join `beds` `d` on((`c`.`id_room` = `d`.`id_room`))) group by `a`.`id_wing`;

drop view view_beds;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_beds` AS select `c`.`id_building` AS `id_building`,`c`.`building` AS `building`,`c`.`id_wing` AS `id_wing`,`c`.`wing` AS `wing`,`a`.`id_room` AS `id_room`,`b`.`room` AS `room`,`a`.`id_bed` AS `id_bed`,`a`.`bed` AS `bed`,`a`.`id_sector` AS `id_sector`,`d`.`sector` AS `sector`,`c`.`r4` AS `r4_wing`,`c`.`r5_ext` AS `r5_ext_wing`,`b`.`r4` AS `r4_room`,`b`.`r5_ext` AS `r5_ext_room`,`a`.`r4` AS `r4`,`a`.`r5_ext` AS `r5_ext`,`a`.`id_mv_bed` AS `id_mv_bed`,`a`.`extension` AS `extension`,`a`.`hl7` AS `hl7`,`a`.`id_reader` AS `id_reader`,`e`.`patient_name` AS `patient_name`,date_format(`e`.`birth_date`,'%d/%m/%Y') AS `birth_date`,`e`.`id_service` AS `id_service`,`e`.`id_mv` AS `id_mv`,`e`.`operations` AS `operations`,`e`.`state` AS `state`,`e`.`c_state` AS `c_state`,`e`.`last_id_mv` AS `last_id_mv`,`e`.`last_operations` AS `last_operations`,`e`.`last_state` AS `last_state`,`e`.`last_c_state` AS `last_c_state`,(select group_concat(concat(`e`.`event_type`,':',`r`.`tap_rule`) order by `e`.`event_type` ASC separator ',') from ((`bed_tap_actions` `x` left join `event_types` `e` on((`e`.`id_event_type` = `x`.`id_event_type`))) left join `tap_rules` `r` on((`r`.`id_tap_rule` = `x`.`id_tap_rule`))) where (`x`.`id_bed` = `a`.`id_bed`) group by `x`.`id_bed`) AS `tap_actions`,(select group_concat(concat(`e`.`event_type`,':',`m`.`msf_rrt_setup`) order by `e`.`event_type` ASC separator ',') from ((`bed_msf_actions` `x` left join `event_types` `e` on((`e`.`id_event_type` = `x`.`id_event_type`))) left join `msf_rrt_setup` `m` on((`m`.`id_msf_rrt_setup` = `x`.`id_msf_rrt_setup`))) where (`x`.`id_bed` = `a`.`id_bed`) group by `x`.`id_bed`) AS `msf_actions` from ((((`beds` `a` join `rooms` `b` on((`a`.`id_room` = `b`.`id_room`))) join `view_wings` `c` on((`b`.`id_wing` = `c`.`id_wing`))) left join `sectors` `d` on((`a`.`id_sector` = `d`.`id_sector`))) left join `services` `e` on((`a`.`id_service` = `e`.`id_service`)));

CREATE TABLE `consoles` (
  `id_console` INT NOT NULL AUTO_INCREMENT,
  `console` VARCHAR(128) NOT NULL,
  `address` VARCHAR(128) NOT NULL,
  `web_address` VARCHAR(128) NULL,
  `sip_address` VARCHAR(128) NULL, 
  `sip_user` VARCHAR(45) NOT NULL,
  `sip_pwd` VARCHAR(45) NOT NULL,
  `auto_setup` BIT NOT NULL,
  `volume` INT NOT NULL,
  PRIMARY KEY (`id_console`),
  UNIQUE INDEX `console_UNIQUE` (`console` ASC),
  UNIQUE INDEX `address_UNIQUE` (`address` ASC),
  UNIQUE INDEX `sip_user_UNIQUE` (`sip_user` ASC)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;

CREATE TABLE `console_beds` (
  `id_console_bed` int(11) NOT NULL AUTO_INCREMENT,
  `id_console` int(11) NOT NULL,
  `id_bed` int(11) NOT NULL,
  PRIMARY KEY (`id_console_bed`),
  UNIQUE KEY `UNIQUE` (`id_console`,`id_bed`),
  KEY `fk_console_beds_1_idx` (`id_console`),
  KEY `fk_console_beds_2_idx` (`id_bed`),
  CONSTRAINT `fk_console_beds_1` FOREIGN KEY (`id_console`) REFERENCES `consoles` (`id_console`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_console_beds_2` FOREIGN KEY (`id_bed`) REFERENCES `beds` (`id_bed`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;

CREATE TABLE `console_event_categories` (
  `id_console_category` int(11) NOT NULL AUTO_INCREMENT,
  `id_console` int(11) NOT NULL,
  `id_event_category` int(11) NOT NULL,
  PRIMARY KEY (`id_console_category`),
  UNIQUE KEY `UNIQUE` (`id_console`,`id_event_category`),
  KEY `fk_console_event_categories_1_idx` (`id_console`),
  KEY `fk_console_event_categories_2_idx` (`id_event_category`),
  CONSTRAINT `fk_console_event_categories_1` FOREIGN KEY (`id_console`) REFERENCES `consoles` (`id_console`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_console_event_categories_2` FOREIGN KEY (`id_event_category`) REFERENCES `event_categories` (`id_event_category`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;

CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_consoles` AS select `a`.`id_console` AS `id_console`,`a`.`console` AS `console`,`a`.`address` AS `address`,`a`.`web_address` AS `web_address`,`a`.`auto_setup` AS `auto_setup`,`a`.`sip_address` AS `sip_address`,`a`.`sip_user` AS `sip_user`,`a`.`sip_pwd` AS `sip_pwd`,`a`.`volume` AS `volume`,group_concat(`c`.`event_category` order by `c`.`event_category` ASC separator ',') AS `event_categories`,group_concat(`c`.`id_event_category` order by `c`.`id_event_category` ASC separator ',') AS `id_event_categories`,(select group_concat(`console_beds`.`id_bed` order by `console_beds`.`id_bed` ASC separator ',') from `console_beds` where (`console_beds`.`id_console` = `a`.`id_console`)) AS `id_beds` from ((`consoles` `a` left join `console_event_categories` `b` on((`a`.`id_console` = `b`.`id_console`))) left join `event_categories` `c` on((`b`.`id_event_category` = `c`.`id_event_category`))) group by `a`.`id_console`;

INSERT INTO `alarm_types` (`id_alarm_type`, `alarm_type`) VALUES (23, "Console: conexão");

CREATE TABLE `console_buttons` (
  `id_console_button` INT NOT NULL AUTO_INCREMENT,
  `id_console` INT NOT NULL,
  `id_room` INT NULL,
  `id_bed` INT NULL,
  `button` INT NOT NULL,
  `label` VARCHAR(15) NOT NULL,
  `destination` VARCHAR(45) NOT NULL,
  PRIMARY KEY (`id_console_button`),
  INDEX `fk_console_buttons_1_idx` (`id_console` ASC),
  INDEX `fk_console_buttons_2_idx` (`id_room` ASC),
  INDEX `fk_console_buttons_3_idx` (`id_bed` ASC),
  CONSTRAINT `fk_console_buttons_1`
    FOREIGN KEY (`id_console`)
    REFERENCES `consoles` (`id_console`)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
  CONSTRAINT `fk_console_buttons_2`
    FOREIGN KEY (`id_room`)
    REFERENCES `rooms` (`id_room`)
    ON DELETE SET NULL
    ON UPDATE CASCADE,
  CONSTRAINT `fk_console_buttons_3`
    FOREIGN KEY (`id_bed`)
    REFERENCES `beds` (`id_bed`)
    ON DELETE SET NULL
    ON UPDATE CASCADE);

# ------------------------
# --- Lamix Marquee IP ---
# ------------------------
ALTER TABLE `marquees` 
CHANGE COLUMN `id_marquee` `id_mc_interface` INT(11) NOT NULL AUTO_INCREMENT ,
CHANGE COLUMN `marquee` `mc_interface` VARCHAR(45) NULL DEFAULT NULL,
RENAME TO `mc_interfaces` ;

CREATE TABLE `marquees` (
  `id_marquee` int(11) NOT NULL AUTO_INCREMENT,
  `marquee` varchar(128) NOT NULL,
  `settings` varchar(128) NOT NULL,
  `format` varchar(128) NOT NULL,
  `empty_text` varchar(128) DEFAULT NULL,
  PRIMARY KEY (`id_marquee`),
  UNIQUE KEY `marquee_UNIQUE` (`marquee`),
  UNIQUE KEY `settings_UNIQUE` (`settings`)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;
CREATE TABLE `marquee_beds` (
  `id_marquee_bed` int(11) NOT NULL AUTO_INCREMENT,
  `id_marquee` int(11) NOT NULL,
  `id_bed` int(11) NOT NULL,
  PRIMARY KEY (`id_marquee_bed`),
  UNIQUE KEY `UNIQUE` (`id_marquee`,`id_bed`),
  KEY `fk_marquee_bed_1_idx` (`id_marquee`),
  KEY `fk_marquee_bed_2_idx` (`id_bed`),
  CONSTRAINT `fk_marquee_bed_1` FOREIGN KEY (`id_marquee`) REFERENCES `marquees` (`id_marquee`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_marquee_bed_2` FOREIGN KEY (`id_bed`) REFERENCES `beds` (`id_bed`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=latin1;
CREATE TABLE `marquee_event_categories` (
  `id_marquee_category` int(11) NOT NULL AUTO_INCREMENT,
  `id_marquee` int(11) NOT NULL,
  `id_event_category` int(11) NOT NULL,
  PRIMARY KEY (`id_marquee_category`),
  UNIQUE KEY `UNIQUE` (`id_marquee`,`id_event_category`),
  KEY `fk_marquee_event_categories_1_idx` (`id_marquee`),
  KEY `fk_marquee_event_categories_2_idx` (`id_event_category`),
  CONSTRAINT `fk_marquee_event_categories_1` FOREIGN KEY (`id_marquee`) REFERENCES `marquees` (`id_marquee`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_marquee_event_categories_2` FOREIGN KEY (`id_event_category`) REFERENCES `event_categories` (`id_event_category`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;

CREATE VIEW `view_marquees` AS select `a`.`id_marquee` AS `id_marquee`,`a`.`marquee` AS `marquee`,`a`.`settings` AS `settings`,`a`.`format` AS `format`,`a`.`empty_text` AS `empty_text`,group_concat(`c`.`event_category` order by `c`.`event_category` ASC separator ',') AS `event_categories`,group_concat(`c`.`id_event_category` order by `c`.`id_event_category` ASC separator ',') AS `id_event_categories`,(select group_concat(`marquee_beds`.`id_bed` order by `marquee_beds`.`id_bed` ASC separator ',') from `marquee_beds` where (`marquee_beds`.`id_marquee` = `a`.`id_marquee`)) AS `id_beds` from ((`marquees` `a` left join `marquee_event_categories` `b` on((`a`.`id_marquee` = `b`.`id_marquee`))) left join `event_categories` `c` on((`b`.`id_event_category` = `c`.`id_event_category`))) group by `a`.`id_marquee`;

INSERT INTO alarm_types (id_alarm_type, alarm_type) VALUES (24, 'Painel LCD: Conexão');

# --------------------------
# --- RRT Response Modes ---
# --------------------------
ALTER TABLE `msf_rrt_setup` 
ADD COLUMN `response_mode` INT NOT NULL DEFAULT 0 AFTER `id_broadcast_group`,
ADD COLUMN `start_delay` INT NOT NULL DEFAULT 0 AFTER `response_mode`,
ADD COLUMN `finish_delay` INT NOT NULL DEFAULT 0 AFTER `start_delay`;

INSERT INTO `text_applications` (`id_text_application`, `text_application`) VALUES (4, 'Cancela aceite');

# --------------------------------------
# --- Transport Priority + Biohazard ---
# --------------------------------------
ALTER TABLE `transports` 
ADD COLUMN `priority` INT NOT NULL DEFAULT 1 AFTER `requester_name`,
ADD COLUMN `biohazard` BIT NOT NULL DEFAULT 0 AFTER `priority`;

DROP VIEW view_transports;
CREATE VIEW `view_transports` AS select `a`.`id_transport` AS `id_transport`,`a`.`id_patient` AS `id_patient`,`a`.`patient_name` AS `patient_name`,`a`.`requester_name` AS `requester_name`,`b`.`transport_type` AS `transport_type`,`c`.`transport_reason` AS `transport_reason`,`a`.`id_transport_type` AS `id_transport_type`,`a`.`id_transport_reason` AS `id_transport_reason`,`a`.`t0` AS `t0`,`a`.`priority` AS `priority`,`a`.`biohazard` AS `biohazard`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t0_event_source` = `event_sources`.`id_event_source`)) AS `t0_event_source`,`a`.`t0_event_source` AS `id_t0_event_source`,`a`.`t0_event_data` AS `t0_event_data`,`a`.`t1` AS `t1`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t1_event_source` = `event_sources`.`id_event_source`)) AS `t1_event_source`,`a`.`t1_event_source` AS `id_t1_event_source`,`a`.`t1_event_data` AS `t1_event_data`,`a`.`t2` AS `t2`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t2_event_source` = `event_sources`.`id_event_source`)) AS `t2_event_source`,`a`.`t2_event_source` AS `id_t2_event_source`,`a`.`t2_event_data` AS `t2_event_data`,`a`.`t3` AS `t3`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t3_event_source` = `event_sources`.`id_event_source`)) AS `t3_event_source`,`a`.`t3_event_source` AS `id_t3_event_source`,`a`.`t3_event_data` AS `t3_event_data`,`a`.`t4` AS `t4`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t4_event_source` = `event_sources`.`id_event_source`)) AS `t4_event_source`,`a`.`t4_event_source` AS `id_t4_event_source`,`a`.`t4_event_data` AS `t4_event_data`,`a`.`cancel_reason` AS `cancel_reason`,(select `msf_log`.`id_msf` from `msf_log` where (`msf_log`.`id_transport` = `a`.`id_transport`) limit 1) AS `id_msf`,`e`.`id_building` AS `id_building0`,`e`.`building` AS `building0`,`e`.`id_wing` AS `id_wing0`,`e`.`wing` AS `wing0`,`e`.`room` AS `room0`,`e`.`bed` AS `bed0`,`e`.`id_sector` AS `id_sector0`,`e`.`sector` AS `sector0`,`f`.`id_building` AS `id_building1`,`f`.`building` AS `building1`,`f`.`id_wing` AS `id_wing1`,`f`.`wing` AS `wing1`,`f`.`room` AS `room1`,`f`.`bed` AS `bed1`,`f`.`id_sector` AS `id_sector1`,`f`.`sector` AS `sector1`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`a`.`t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t1_date`,date_format(from_unixtime((`a`.`t2` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t2_date`,date_format(from_unixtime((`a`.`t3` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t3_date`,date_format(from_unixtime((`a`.`t4` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t4_date`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y') AS `t0_day`,date_format(from_unixtime((`a`.`t0` / 1000)),'%H:%i:%s') AS `t0_time`,if((date_format(from_unixtime((`a`.`t0` / 1000)),'%H:%i:%s') between '07:00:00' and '18:59:59'),0,1) AS `shift`,`a`.`allocation_time` AS `allocation_time`,`a`.`accept_time` AS `accept_time`,`a`.`response_time` AS `response_time`,`a`.`activity_time` AS `activity_time`,`a`.`total_time` AS `total_time`,concat('',sec_to_time(`a`.`allocation_time`)) AS `allocation`,concat('',sec_to_time(`a`.`accept_time`)) AS `accept`,concat('',sec_to_time(`a`.`response_time`)) AS `response`,concat('',sec_to_time(`a`.`activity_time`)) AS `activity`,concat('',sec_to_time(`a`.`total_time`)) AS `total`,group_concat(`d`.`handset_result` order by `d`.`result` ASC separator ',') AS `handsets`,group_concat(`d`.`result` order by `d`.`result` ASC separator ',') AS `handset_attendances` from (((((`transports` `a` join `transport_types` `b` on((`a`.`id_transport_type` = `b`.`id_transport_type`))) join `transport_reasons` `c` on((`a`.`id_transport_reason` = `c`.`id_transport_reason`))) left join `view_msf_log2` `d` on((`a`.`id_transport` = `d`.`id_transport`))) join `view_beds` `e` on((`a`.`id_bed0` = `e`.`id_bed`))) join `view_beds` `f` on((`a`.`id_bed1` = `f`.`id_bed`))) group by `a`.`id_transport`;

# ------------------------
# --- Transport Alarms ---
# ------------------------
INSERT INTO `alarm_types` (`id_alarm_type`, `alarm_type`) VALUES (25, 'Transporte: tempo máximo excedido');
ALTER TABLE `alarms` 
CHANGE COLUMN `alarm_data` `alarm_data` VARCHAR(16384) NOT NULL ;

# -----------------------------------------------
# --- IVR Logins / Staff auth merge / VoxPath ---
# -----------------------------------------------

# -- field map:
# -- id_handset_login >>> id_staff_member
# -- id_card		  >>> id_staff_member
# -- id_pager		  >>> id_staff_member
# -- username         >>> staff_member
# -- handset_login    >>> registration

CREATE TABLE `staff_members` (
  `id_staff_member` int(11) NOT NULL AUTO_INCREMENT,
  `staff_member` varchar(150) NULL,
  `registration` varchar(64) DEFAULT NULL,
  `pager` varchar(24) DEFAULT NULL,
  `card` bigint(20) DEFAULT NULL,
  `remarks` varchar(128) DEFAULT NULL,
  `transport` BIT DEFAULT NULL,
  PRIMARY KEY (`id_staff_member`),
  UNIQUE KEY `staff_member_UNIQUE` (`staff_member`)
) ENGINE=InnoDB DEFAULT CHARSET=latin1;
ALTER TABLE `staff_members` 
ADD UNIQUE INDEX `pager_UNIQUE` (`pager` ASC),
ADD UNIQUE INDEX `registration_UNIQUE` (`registration` ASC),
ADD UNIQUE INDEX `card_UNIQUE` (`card` ASC);

# -- migrate handset_logins into staff_members
INSERT INTO staff_members (id_staff_member, staff_member, registration, transport) 
SELECT id_handset_login, username, handset_login, transport FROM view_handset_logins;

# -- migrate cards into staff_members
# -- BADIM case (duplicate username on cards)
INSERT INTO staff_members (staff_member, card) 
SELECT IF(username IN
(SELECT username FROM cards GROUP BY username HAVING count(username) > 1), NULL, username), card FROM cards;
# -- SELECT username, card FROM cards
# -- ON DUPLICATE KEY UPDATE staff_members.card=cards.card;

# -- migrate pagers into staff_members
INSERT INTO staff_members (staff_member, pager, remarks) 
SELECT username, pager, comments FROM pagers
ON DUPLICATE KEY UPDATE staff_members.pager=pagers.pager, staff_members.remarks=pagers.comments;

# -- fix handsets
ALTER TABLE `handsets` 
DROP FOREIGN KEY `fk_handsets_2`;
ALTER TABLE `handsets` 
DROP INDEX `fk_handsets_2_idx`;

ALTER TABLE `handsets` 
CHANGE COLUMN `id_handset_login` `id_staff_member` INT(11) NULL DEFAULT NULL ;
ALTER TABLE `handsets` 
ADD CONSTRAINT `fk_handsets_2`
  FOREIGN KEY (`id_staff_member`)
  REFERENCES `staff_members` (`id_staff_member`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;

# -- fix msf_log
ALTER TABLE `msf_log` 
DROP FOREIGN KEY `fk_msf_log_5`;
ALTER TABLE `msf_log` 
DROP INDEX `fk_msf_log_5_idx` ;   
ALTER TABLE `msf_log` 
CHANGE COLUMN `id_handset_login` `id_staff_member` INT(11) NULL DEFAULT NULL ,
ADD INDEX `fk_msf_log_5_idx` (`id_staff_member` ASC);
ALTER TABLE `msf_log` 
ADD CONSTRAINT `fk_msf_log_5`
  FOREIGN KEY (`id_staff_member`)
  REFERENCES `staff_members` (`id_staff_member`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;

# -- fix attendances
ALTER TABLE `attendances` 
DROP FOREIGN KEY `fk_presences_cards`;
ALTER TABLE `attendances` 
DROP INDEX `fk_presences_cards_idx` ;

ALTER TABLE `attendances` 
CHANGE COLUMN `id_card` `id_staff_member` INT(11) DEFAULT NULL ,
CHANGE COLUMN `username` `staff_member` VARCHAR(150) NOT NULL ,
ADD INDEX `fk_attendances_2_idx` (`id_staff_member` ASC);

UPDATE attendances a 
INNER JOIN staff_members b ON a.card=b.card
SET a.id_staff_member=b.id_staff_member;

ALTER TABLE `attendances` 
ADD CONSTRAINT `fk_attendances_2`
  FOREIGN KEY (`id_staff_member`)
  REFERENCES `staff_members` (`id_staff_member`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;

# -- fix tap_step_pagers --
ALTER TABLE `tap_step_pagers` 
ADD COLUMN `id_staff_member` INT(11) DEFAULT NULL;

UPDATE tap_step_pagers a 
INNER JOIN pagers b ON a.id_pager=b.id_pager
INNER JOIN staff_members c ON c.pager=b.pager
SET a.id_staff_member=c.id_staff_member;

ALTER TABLE `tap_step_pagers` 
CHANGE COLUMN `id_staff_member` `id_staff_member` INT(11) NOT NULL;

ALTER TABLE `tap_step_pagers` 
DROP FOREIGN KEY `fk_tap_step_pagers_2`;
ALTER TABLE `tap_step_pagers` 
DROP INDEX `fk_tap_step_pagers_2_idx` ;
ALTER TABLE `tap_step_pagers` 
DROP INDEX `UNIQUE_step_pager`;
ALTER TABLE `tap_step_pagers` 
DROP COLUMN id_pager;

ALTER TABLE `tap_step_pagers` 
ADD INDEX `fk_tap_step_pagers_2_idx` (`id_staff_member` ASC);
ALTER TABLE `tap_step_pagers` 
ADD CONSTRAINT `fk_tap_step_pagers_2`
  FOREIGN KEY (`id_staff_member`)
  REFERENCES `staff_members` (`id_staff_member`)
  ON DELETE CASCADE
  ON UPDATE CASCADE;
  
ALTER TABLE `tap_step_pagers` 
ADD UNIQUE INDEX `UNIQUE_tap_step_pagers` (`id_tap_step` ASC, `id_staff_member` ASC);

# -- fix tap_cancel_pagers --
ALTER TABLE `tap_cancel_pagers` 
ADD COLUMN `id_staff_member` INT(11) DEFAULT NULL;

UPDATE tap_cancel_pagers a 
INNER JOIN pagers b ON a.id_pager=b.id_pager
INNER JOIN staff_members c ON c.pager=b.pager
SET a.id_staff_member=c.id_staff_member;

ALTER TABLE `tap_cancel_pagers` 
CHANGE COLUMN `id_staff_member` `id_staff_member` INT(11) NOT NULL;

ALTER TABLE `tap_cancel_pagers` 
DROP FOREIGN KEY `fk_tap_cancel_pagers_2`;
ALTER TABLE `tap_cancel_pagers` 
DROP INDEX `fk_tap_cancel_pagers_2_idx` ;
ALTER TABLE `tap_cancel_pagers` 
DROP INDEX `UNIQUE`;
ALTER TABLE `tap_cancel_pagers` 
DROP COLUMN id_pager;

ALTER TABLE `tap_cancel_pagers` 
ADD INDEX `fk_tap_cancel_pagers_2_idx` (`id_staff_member` ASC);
ALTER TABLE `tap_cancel_pagers` 
ADD CONSTRAINT `fk_tap_cancel_pagers_2`
  FOREIGN KEY (`id_staff_member`)
  REFERENCES `staff_members` (`id_staff_member`)
  ON DELETE CASCADE
  ON UPDATE CASCADE;
  
ALTER TABLE `tap_cancel_pagers` 
ADD UNIQUE INDEX `UNIQUE_tap_cancel_pagers` (`id_tap_rule` ASC, `id_staff_member` ASC);

# -- free to discard
DROP TABLE cards;
DROP TABLE handset_logins;
DROP TABLE pagers;

# -- fix views
DROP VIEW view_handset_logins;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_registrations` AS select `staff_members`.`id_staff_member` AS `id_staff_member`,`staff_members`.`staff_member` AS `staff_member`,`staff_members`.`registration` AS `registration`,`staff_members`.`remarks` AS `remarks`,`staff_members`.`transport` AS `transport` from `staff_members` where (`staff_members`.`registration` is not null);

DROP VIEW view_pagers;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_pagers` AS select `staff_members`.`id_staff_member` AS `id_staff_member`,`staff_members`.`staff_member` AS `staff_member`,`staff_members`.`pager` AS `pager`,`staff_members`.`transport` AS `transport`,`staff_members`.`remarks` AS `remarks`,concat(`staff_members`.`staff_member`,' (',`staff_members`.`pager`,')') AS `pager_user` from `staff_members` where (`staff_members`.`pager` is not null);

DROP VIEW view_attendances;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_attendances` AS select `a`.`id_attendance` AS `id_attendance`,`a`.`id_event` AS `id_event`,`a`.`id_exit_reason` AS `id_exit_reason`,`a`.`id_staff_member` AS `id_staff_member`,`a`.`card` AS `card`,`a`.`staff_member` AS `staff_member`,`a`.`enter_epoch` AS `enter_epoch`,`a`.`exit_epoch` AS `exit_epoch`,(((`a`.`exit_epoch` - `a`.`enter_epoch`) / 1000) DIV 1) AS `elapsed`,sec_to_time(floor(((`a`.`exit_epoch` - `a`.`enter_epoch`) / 1000))) AS `elapsed_fmt`,date_format(from_unixtime((`a`.`exit_epoch` / 1000)),'%d/%m/%Y %H:%i:%s') AS `exit_date`,date_format(from_unixtime((`a`.`enter_epoch` / 1000)),'%d/%m/%Y %H:%i:%s') AS `enter_date`,`c`.`id_event_type` AS `id_event_type`,`c`.`event_type` AS `event_type`,`d`.`id_wing` AS `id_wing`,`d`.`id_building` AS `id_building`,`d`.`building` AS `building`,`d`.`wing` AS `wing`,`d`.`room` AS `room`,`d`.`bed` AS `bed`,`e`.`exit_reason` AS `exit_reason`,`f`.`id_event_category` AS `id_event_category`,`f`.`event_category` AS `event_category`,`a`.`id_badge` AS `id_badge`,`g`.`badge` AS `badge`,`g`.`badge_name` AS `badge_name` from ((((((`attendances` `a` join `events` `b` on((`a`.`id_event` = `b`.`id_event`))) join `event_types` `c` on((`b`.`id_event_type` = `c`.`id_event_type`))) join `view_beds` `d` on((`b`.`id_bed` = `d`.`id_bed`))) join `exit_reasons` `e` on((`a`.`id_exit_reason` = `e`.`id_exit_reason`))) join `event_categories` `f` on((`c`.`id_event_category` = `f`.`id_event_category`))) left join `badges` `g` on((`a`.`id_badge` = `g`.`id_badge`)));

DROP VIEW view_msf_log;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_msf_log` AS select `a`.`id_msf_log` AS `id_msf_log`,`a`.`id_event` AS `id_event`,`a`.`id_msf` AS `id_msf`,`a`.`id_handset` AS `id_handset`,`a`.`id_msf_state` AS `id_msf_state`,`a`.`s0_t0` AS `s0_t0`,`a`.`s0_t1` AS `s0_t1`,`a`.`s1_t0` AS `s1_t0`,`a`.`s1_t1` AS `s1_t1`,`a`.`s2_t0` AS `s2_t0`,`a`.`s2_t1` AS `s2_t1`,(((`a`.`s0_t1` - `b`.`t0`) / 1000) DIV 1) AS `s0_elapsed`,(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000) DIV 1) AS `s1_elapsed`,(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000) DIV 1) AS `s2_elapsed`,sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) AS `s0_elapsed_fmt`,sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) AS `s1_elapsed_fmt`,sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) AS `s2_elapsed_fmt`,date_format(from_unixtime((`a`.`s0_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s0_date`,date_format(from_unixtime((`a`.`s1_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s1_date`,date_format(from_unixtime((`a`.`s2_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s2_date`,`b`.`t0` AS `t0`,date_format(from_unixtime((`b`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,`g`.`id_event_category` AS `id_event_category`,`g`.`event_category` AS `event_category`,`c`.`id_event_type` AS `id_event_type`,`c`.`event_type` AS `event_type`,`d`.`id_building` AS `id_building`,`d`.`building` AS `building`,`d`.`id_wing` AS `id_wing`,`d`.`wing` AS `wing`,`d`.`room` AS `room`,`d`.`bed` AS `bed`,`e`.`msf_state` AS `msf_state`,`f`.`handset` AS `handset`,`f`.`address` AS `address`,concat(ifnull(`h`.`staff_member`,`f`.`handset`),' [',`e`.`msf_state`,' ',convert((case when (`a`.`id_msf_state` = 1) then sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) when (`a`.`id_msf_state` = 2) then sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) when (`a`.`id_msf_state` = 3) then sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) else '' end) using latin1),']') AS `result`,`h`.`id_staff_member` AS `id_staff_member`,`h`.`registration` AS `registration`,`h`.`staff_member` AS `staff_member` from (((((((`msf_log` `a` join `events` `b` on((`a`.`id_event` = `b`.`id_event`))) join `event_types` `c` on((`b`.`id_event_type` = `c`.`id_event_type`))) join `view_beds` `d` on((`b`.`id_bed` = `d`.`id_bed`))) join `msf_states` `e` on((`a`.`id_msf_state` = `e`.`id_msf_state`))) join `handsets` `f` on((`a`.`id_handset` = `f`.`id_handset`))) join `event_categories` `g` on((`c`.`id_event_category` = `g`.`id_event_category`))) left join `staff_members` `h` on((`a`.`id_staff_member` = `h`.`id_staff_member`)));

DROP VIEW view_msf_log2;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_msf_log2` AS select `a`.`id_msf_log` AS `id_msf_log`,`a`.`id_transport` AS `id_transport`,`b`.`id_patient` AS `id_patient`,`b`.`patient_name` AS `patient_name`,`b`.`requester_name` AS `requester_name`,`a`.`id_msf` AS `id_msf`,`a`.`id_handset` AS `id_handset`,`a`.`id_msf_state` AS `id_msf_state`,`a`.`s0_t0` AS `s0_t0`,`a`.`s0_t1` AS `s0_t1`,`a`.`s1_t0` AS `s1_t0`,`a`.`s1_t1` AS `s1_t1`,`a`.`s2_t0` AS `s2_t0`,`a`.`s2_t1` AS `s2_t1`,(((`a`.`s0_t1` - `b`.`t0`) / 1000) DIV 1) AS `s0_elapsed`,(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000) DIV 1) AS `s1_elapsed`,(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000) DIV 1) AS `s2_elapsed`,sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) AS `s0_elapsed_fmt`,sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) AS `s1_elapsed_fmt`,sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) AS `s2_elapsed_fmt`,date_format(from_unixtime((`a`.`s0_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s0_date`,date_format(from_unixtime((`a`.`s1_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s1_date`,date_format(from_unixtime((`a`.`s2_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s2_date`,`b`.`t0` AS `t0`,date_format(from_unixtime((`b`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`b`.`t0` / 1000)),'%H:%i:%s') AS `t0_time`,if((date_format(from_unixtime((`b`.`t0` / 1000)),'%H:%i:%s') between '07:00:00' and '18:59:59'),0,1) AS `shift`,`b`.`id_transport_type` AS `id_transport_type`,`c`.`transport_type` AS `transport_type`,`b`.`id_transport_reason` AS `id_transport_reason`,`d`.`transport_reason` AS `transport_reason`,`e`.`id_building` AS `id_building0`,`e`.`building` AS `building0`,`e`.`id_wing` AS `id_wing0`,`e`.`wing` AS `wing0`,`e`.`room` AS `room0`,`e`.`bed` AS `bed0`,`e`.`sector` AS `sector0`,`e`.`id_sector` AS `id_sector0`,`f`.`id_building` AS `id_building1`,`f`.`building` AS `building1`,`f`.`id_wing` AS `id_wing1`,`f`.`wing` AS `wing1`,`f`.`room` AS `room1`,`f`.`bed` AS `bed1`,`f`.`sector` AS `sector1`,`f`.`id_sector` AS `id_sector1`,`g`.`msf_state` AS `msf_state`,`h`.`handset` AS `handset`,`h`.`address` AS `address`,concat(`h`.`address`,' (',ifnull(`i`.`staff_member`,`h`.`handset`),')') AS `handset_result`,concat(ifnull(`i`.`staff_member`,`h`.`handset`),' [',`g`.`msf_state`,' ',convert((case when (`a`.`id_msf_state` = 1) then sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) when (`a`.`id_msf_state` = 2) then sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) when (`a`.`id_msf_state` = 3) then sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) else '' end) using latin1),']') AS `result`,`i`.`id_staff_member` AS `id_staff_member`,`i`.`registration` AS `registration`,`i`.`staff_member` AS `staff_member`,if(((`b`.`t4_event_source` = 6) or ((`b`.`t4_event_source` = 4) and isnull(`b`.`cancel_reason`))),TRUE,FALSE) AS `transport_finished` from ((((((((`msf_log` `a` join `transports` `b` on((`a`.`id_transport` = `b`.`id_transport`))) join `transport_types` `c` on((`b`.`id_transport_type` = `c`.`id_transport_type`))) join `transport_reasons` `d` on((`b`.`id_transport_reason` = `d`.`id_transport_reason`))) join `view_beds` `e` on((`b`.`id_bed0` = `e`.`id_bed`))) join `view_beds` `f` on((`b`.`id_bed1` = `f`.`id_bed`))) join `msf_states` `g` on((`a`.`id_msf_state` = `g`.`id_msf_state`))) join `handsets` `h` on((`a`.`id_handset` = `h`.`id_handset`))) left join `staff_members` `i` on((`a`.`id_staff_member` = `i`.`id_staff_member`)));

DROP VIEW view_events;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_events` AS select `a`.`id_event` AS `id_event`,`e`.`event_category` AS `event_category`,`e`.`id_event_category` AS `id_event_category`,`a`.`id_event_type` AS `id_event_type`,`a`.`id_bed` AS `id_bed`,`a`.`t0` AS `t0`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t0_event_source` = `event_sources`.`id_event_source`)) AS `t0_event_source`,`a`.`t0_event_source` AS `id_t0_event_source`,`a`.`t0_event_data` AS `t0_event_data`,`a`.`t1` AS `t1`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t1_event_source` = `event_sources`.`id_event_source`)) AS `t1_event_source`,`a`.`t1_event_source` AS `id_t1_event_source`,`a`.`t1_event_data` AS `t1_event_data`,`a`.`t2` AS `t2`,(select `event_sources`.`event_source` from `event_sources` where (`a`.`t2_event_source` = `event_sources`.`id_event_source`)) AS `t2_event_source`,`a`.`t2_event_source` AS `id_t2_event_source`,`a`.`t2_event_data` AS `t2_event_data`,`a`.`cancel_reason` AS `cancel_reason`,`b`.`event_type` AS `event_type`,(select `msf_log`.`id_msf` from `msf_log` where (`msf_log`.`id_event` = `a`.`id_event`) limit 1) AS `id_msf`,`d`.`id_building` AS `id_building`,`d`.`building` AS `building`,`d`.`id_wing` AS `id_wing`,`d`.`wing` AS `wing`,`d`.`id_room` AS `id_room`,`d`.`room` AS `room`,`d`.`bed` AS `bed`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`a`.`t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t1_date`,date_format(from_unixtime((`a`.`t2` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t2_date`,`a`.`response_time` AS `response_time`,`a`.`activity_time` AS `activity_time`,`a`.`total_time` AS `total_time`,concat('',sec_to_time(`a`.`response_time`)) AS `response`,concat('',sec_to_time(`a`.`activity_time`)) AS `activity`,concat('',sec_to_time(`a`.`total_time`)) AS `total`,group_concat(`c`.`result` order by `c`.`result` ASC separator ',') AS `handset_attendances`,group_concat(concat(`cc`.`staff_member`,' (',sec_to_time(floor(((`cc`.`exit_epoch` - `cc`.`enter_epoch`) / 1000))),')') separator ',') AS `card_attendances` from (((((`events` `a` join `event_types` `b` on((`a`.`id_event_type` = `b`.`id_event_type`))) left join `view_msf_log` `c` on((`a`.`id_event` = `c`.`id_event`))) left join `attendances` `cc` on((`a`.`id_event` = `cc`.`id_event`))) join `view_beds` `d` on((`a`.`id_bed` = `d`.`id_bed`))) join `event_categories` `e` on((`b`.`id_event_category` = `e`.`id_event_category`))) group by `a`.`id_event`;

DROP VIEW view_handsets;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_handsets` AS select `a`.`id_handset` AS `id_handset`,`a`.`address` AS `address`,`a`.`handset` AS `handset`,concat(`a`.`handset`,' (',`a`.`address`,')') AS `handset_desc`,`a`.`alarm_battery_level` AS `alarm_battery_level`,`a`.`alarm_signal_errors` AS `alarm_signal_errors`,`a`.`check_interval` AS `check_interval`,`a`.`id_msf_alarm_setup` AS `id_msf_alarm_setup`,`a`.`check_time` AS `check_time`,date_format(from_unixtime(((`a`.`check_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `check_date`,concat('',sec_to_time((unix_timestamp(now()) - ((`a`.`check_time` / 1000) DIV 1)))) AS `check_elapsed`,`a`.`battery` AS `battery`,`a`.`charging` AS `charging`,`a`.`rpn0` AS `rpn0`,`a`.`rssi0` AS `rssi0`,`a`.`rpn1` AS `rpn1`,`a`.`rssi1` AS `rssi1`,`a`.`rpn2` AS `rpn2`,`a`.`rssi2` AS `rssi2`,`a`.`rpn3` AS `rpn3`,`a`.`rssi3` AS `rssi3`,`a`.`rpn4` AS `rpn4`,`a`.`rssi4` AS `rssi4`,group_concat(`c`.`broadcast_group` order by `c`.`broadcast_group` ASC separator ',') AS `group_list`,group_concat(`c`.`id_broadcast_group` order by `c`.`broadcast_group` ASC separator ',') AS `group_ids`,group_concat(`c`.`transport` order by `c`.`broadcast_group` ASC separator ',') AS `group_transports`,`a`.`login_time` AS `login_time`,if((sum(`c`.`transport`) > 0),TRUE,FALSE) AS `has_transport`,date_format(from_unixtime(((`a`.`login_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `login_date`,`d`.`id_staff_member` AS `id_staff_member`,`d`.`registration` AS `registration`,`d`.`staff_member` AS `staff_member` from (((`handsets` `a` left join `handset_groups` `b` on((`a`.`id_handset` = `b`.`id_handset`))) left join `broadcast_groups` `c` on((`b`.`id_broadcast_group` = `c`.`id_broadcast_group`))) left join `staff_members` `d` on((`a`.`id_staff_member` = `d`.`id_staff_member`))) group by `a`.`id_handset`;

DROP VIEW view_tap_steps;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_tap_steps` AS select `a`.`id_tap_step` AS `id_tap_step`,`a`.`id_tap_rule` AS `id_tap_rule`,`a`.`offset` AS `offset`,group_concat(`b`.`id_staff_member` separator ',') AS `pager_list`,group_concat(concat(`c`.`staff_member`,' (',`c`.`pager`,')') order by `c`.`staff_member` ASC separator ',') AS `pagers` from ((`tap_steps` `a` left join `tap_step_pagers` `b` on((`a`.`id_tap_step` = `b`.`id_tap_step`))) join `view_pagers` `c` on((`b`.`id_staff_member` = `c`.`id_staff_member`))) group by `a`.`id_tap_step`;

DROP VIEW view_tap_cancel_pagers;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_tap_cancel_pagers` AS select `a`.`id_tap_rule` AS `id_tap_rule`,group_concat(concat(`b`.`pager`,' (',`b`.`staff_member`,')') order by `b`.`pager` ASC separator ',') AS `cancel_pagers` from (`tap_cancel_pagers` `a` join `view_pagers` `b` on((`a`.`id_staff_member` = `b`.`id_staff_member`))) group by `a`.`id_tap_rule`;

# -- voxpath
CREATE TABLE `vp_apps` (
  `id_vp_app` int(11) NOT NULL AUTO_INCREMENT,
  `vp_app` varchar(45) NOT NULL,
  `code` text NOT NULL,
  PRIMARY KEY (`id_vp_app`),
  UNIQUE KEY `vp_app_UNIQUE` (`vp_app`)
) ENGINE=InnoDB DEFAULT CHARSET=latin1;

# -- rrt app
insert into vp_apps(vp_app, code) values ('TRR', '{\"id\":5,\"name\":\"TRR\",\"version\":\"1.1\",\"initialState\":\"Bootstrap\",\"messagePath\":\"rrt\",\"hangupScriptEnabled\":false,\"vars\":{\"url\":\"http://localhost/multitone/api\",\"skipConfirm\":\"NONE\",\"askEvent\":\"0\",\"askRegistration\":\"NONE\"},\"states\":[{\"x\":10.0,\"y\":10.0,\"type\":\"START\",\"name\":\"Início\",\"defaultConnections\":{\"P\":\"Bootstrap\"},\"connections\":{}},{\"timeout\":5,\"digits\":5,\"stopDigits\":\"#\",\"echoType\":\"NO_ECHO\",\"msg\":{\"stopDigits\":\"@\",\"messages\":[{\"type\":\"FILE\",\"value\":\"confirme_codigo.wav\"}]},\"x\":480.0,\"y\":160.0,\"type\":\"MULTI_DIGIT\",\"name\":\"Confirma codigo\",\"defaultConnections\":{\"T\":\"Verifica codigo\",\"D\":\"Verifica codigo\"},\"connections\":{}},{\"msg\":{\"stopDigits\":\"\",\"messages\":[{\"type\":\"FILE\",\"value\":\"{error}\"}]},\"x\":280.0,\"y\":520.0,\"type\":\"MESSAGE\",\"name\":\"Erro\",\"defaultConnections\":{\"P\":\"\"},\"connections\":{}},{\"msg\":{\"stopDigits\":\"\",\"messages\":[{\"type\":\"FILE\",\"value\":\"{event}\"},{\"type\":\"FILE\",\"value\":\"{message}\"}]},\"x\":560.0,\"y\":820.0,\"type\":\"MESSAGE\",\"name\":\"Confirmacao\",\"defaultConnections\":{\"P\":\"\"},\"connections\":{}},{\"code\":\"var codigo \\u003d app.stateMap[\\u0027Confirma codigo\\u0027].lastInput;\\nvar dnis \\u003d session.getVariable(\\u0027multitone_code\\u0027);\\nif (codigo \\u003d\\u003d\\u003d dnis) {\\n\\tstateExit \\u003d \\u00271\\u0027;\\n} else {\\n\\tapp.vars[\\u0027error\\u0027] \\u003d \\u0027codigo_incorreto.wav\\u0027;\\n\\tstateExit \\u003d \\u0027E\\u0027;\\n}\\n\",\"x\":488.0,\"y\":280.0,\"type\":\"SCRIPT\",\"name\":\"Verifica codigo\",\"defaultConnections\":{\"E\":\"Erro\"},\"connections\":{\"1\":\"Verifica leitos\"}},{\"code\":\"var curl \\u003d new CURL();\\nvar src \\u003d (typeof app.vars.staff !\\u003d\\u003d \\u0027undefined\\u0027) ? \\u0027URA-\\u0027 + encodeURIComponent(app.vars.staff) : \\u0027URA\\u0027;\\nvar qr \\u003d app.vars[\\u0027query\\u0027];\\nvar command \\u003d qr.codeData.command;\\nvar eventId \\u003d qr.codeData.eventId;\\nvar bedId \\u003d app.vars[\\u0027bedId\\u0027];\\nvar path \\u003d \\u0027?src\\u003d\\u0027 + src + \\u0027\\u0026action\\u003dEXECUTE\\u0026command\\u003d\\u0027 + command + \\u0027\\u0026eventId\\u003d\\u0027 + eventId + \\u0027\\u0026bedId\\u003d\\u0027 + bedId;\\nvar res \\u003d curl.run(\\u0027GET\\u0027, app.vars[\\u0027url\\u0027] + path, \\u0027\\u0027, \\n\\tfunction(curlResult) {\\n\\t\\tlog(\\u0027info\\u0027, \\u0027EXECUTE: [\\u0027 + curlResult + \\u0027]\\u0027);\\n\\t\\ttry {\\n\\t\\t\\tvar res \\u003d JSON.parse(curlResult);\\n\\t\\t\\tif (res.result \\u003d\\u003d\\u003d \\u0027ERR_SUCCESS_ENABLED\\u0027) {\\n\\t\\t\\t\\tapp.vars[\\u0027message\\u0027] \\u003d \\u0027enabled.wav\\u0027;\\n\\t\\t\\t\\tstateExit \\u003d \\u00271\\u0027;\\n\\t\\t\\t} else if (res.result \\u003d\\u003d\\u003d \\u0027ERR_SUCCESS_DISABLED\\u0027) {\\n\\t\\t\\t\\tapp.vars[\\u0027message\\u0027] \\u003d \\u0027disabled.wav\\u0027;\\n\\t\\t\\t\\tstateExit \\u003d \\u00271\\u0027;\\n\\t\\t\\t} else if (res.result \\u003d\\u003d \\u0027ERR_NOT_STARTED\\u0027) {\\n\\t\\t\\t\\tapp.vars[\\u0027message\\u0027] \\u003d \\u0027not_started.wav\\u0027;\\n\\t\\t\\t\\tstateExit \\u003d \\u00271\\u0027;\\n\\t\\t\\t} else if (res.result \\u003d\\u003d \\u0027ERR_SUCCESS_STARTED\\u0027) {\\n\\t\\t\\t\\tapp.vars[\\u0027message\\u0027] \\u003d \\u0027started.wav\\u0027;\\n\\t\\t\\t\\tstateExit \\u003d \\u00271\\u0027;\\n\\t\\t\\t} else if (res.result \\u003d\\u003d \\u0027ERR_ALREADY_STARTED\\u0027) {\\n\\t\\t\\t\\tapp.vars[\\u0027message\\u0027] \\u003d \\u0027already_started.wav\\u0027;\\n\\t\\t\\t\\tstateExit \\u003d \\u00271\\u0027;\\n\\t\\t\\t} else {\\n\\t\\t\\t\\tstateExit \\u003d \\u0027E\\u0027;\\n\\t\\t\\t}\\n\\t\\t} catch (e) {\\n\\t\\t\\tlog(\\u0027error\\u0027, e);\\n\\t\\t\\tstateExit \\u003d \\u0027E\\u0027;\\n\\t\\t}\\n\\t}\\n);\\n\",\"x\":560.0,\"y\":700.0,\"type\":\"SCRIPT\",\"name\":\"Evento\",\"defaultConnections\":{\"E\":\"Erro\"},\"connections\":{\"1\":\"Confirmacao\"}},{\"code\":\"var curl \\u003d new CURL();\\nvar src \\u003d \\u0027URA\\u0027;\\nvar event \\u003d session.getVariable(\\u0027multitone_code\\u0027);\\nvar extension \\u003d session.getVariable(\\u0027caller_id_number\\u0027);\\nvar path \\u003d \\u0027?src\\u003d\\u0027 + src + \\u0027\\u0026action\\u003dQUERY\\u0026event\\u003d\\u0027 + event + \\u0027\\u0026extension\\u003d\\u0027 + extension;\\nevent \\u003d event.replace(/\\\\*/g, \\u0027\\u0027);\\nevent \\u003d event.slice(0, -1) + \\\"0.wav\\\";\\napp.vars[\\u0027event\\u0027] \\u003d event;\\napp.vars[\\u0027error\\u0027] \\u003d \\u0027erro.wav\\u0027;\\n\\nvar res \\u003d curl.run(\\u0027GET\\u0027, app.vars[\\u0027url\\u0027] + path, \\u0027\\u0027, \\n\\tfunction(curlResult) {\\n\\t\\tlog(\\u0027info\\u0027, \\u0027QUERY: [\\u0027 + curlResult + \\u0027]\\u0027);\\n\\t\\ttry {\\n\\t\\t\\tvar qr \\u003d JSON.parse(curlResult);\\n\\t\\t\\tapp.vars[\\u0027query\\u0027] \\u003d qr;\\n\\t\\t\\tif (qr.result !\\u003d\\u003d \\u0027ERR_QUERY_RESULT\\u0027) {\\n\\t\\t\\t    if (qr.result \\u003d\\u003d\\u003d \\u0027ERR_INVALID_EVENT\\u0027) {\\n\\t\\t\\t        app.vars[\\u0027error\\u0027] \\u003d \\u0027codigo_inexistente.wav\\u0027;\\n\\t\\t\\t    }\\n\\t\\t\\t\\tstateExit \\u003d \\u0027E\\u0027;\\n\\t\\t\\t} else if (qr.codeData.eventId \\u003d\\u003d -1) {\\n\\t\\t\\t\\tapp.vars[\\u0027error\\u0027] \\u003d \\u0027codigo_inexistente.wav\\u0027;\\n\\t\\t\\t\\tstateExit \\u003d \\u0027E\\u0027;\\n\\t\\t\\t} else if (app.vars.skipConfirm.split(\\u0027,\\u0027).indexOf(qr.codeData.eventId + \\u0027\\u0027) !\\u003d -1) {\\n\\t\\t\\t\\tstateExit \\u003d \\u00272\\u0027;\\n\\t\\t\\t} else {\\n\\t\\t\\t\\tstateExit \\u003d \\u00271\\u0027;\\n\\t\\t\\t}\\n\\t\\t} catch (e) {\\n\\t\\t\\tlog(\\u0027error\\u0027, e);\\n\\t\\t\\tstateExit \\u003d \\u0027E\\u0027;\\n\\t\\t}\\n\\t}\\n);\\n\",\"x\":280.0,\"y\":40.0,\"type\":\"SCRIPT\",\"name\":\"Consulta dados\",\"defaultConnections\":{\"E\":\"Erro\"},\"connections\":{\"1\":\"Confirma codigo\",\"2\":\"Verifica leitos\"}},{\"code\":\"var qr \\u003d app.vars[\\u0027query\\u0027]\\nif (qr.bedList.length \\u003d\\u003d 0) {\\n\\tstateExit \\u003d \\u00273\\u0027;\\n} else if (qr.bedList.length \\u003e 1) {\\n\\tstateExit \\u003d \\u00272\\u0027;\\n} else {\\n\\tapp.vars[\\u0027bedId\\u0027] \\u003d qr.bedList[0].bedId;\\n\\tstateExit \\u003d \\u00271\\u0027;\\n}\",\"x\":664.0,\"y\":161.0,\"type\":\"SCRIPT\",\"name\":\"Verifica leitos\",\"defaultConnections\":{\"E\":\"Erro\"},\"connections\":{\"1\":\"Verifica matricula\",\"2\":\"Leito\",\"3\":\"Quarto\"}},{\"timeout\":5,\"digits\":4,\"stopDigits\":\"\",\"echoType\":\"NO_ECHO\",\"msg\":{\"stopDigits\":\"@\",\"messages\":[{\"type\":\"FILE\",\"value\":\"ramal.wav\"}]},\"x\":832.0,\"y\":161.0,\"type\":\"MULTI_DIGIT\",\"name\":\"Quarto\",\"defaultConnections\":{\"T\":\"Consulta quarto\",\"D\":\"Consulta quarto\"},\"connections\":{}},{\"code\":\"var curl \\u003d new CURL();\\nvar src \\u003d \\u0027URA\\u0027;\\nvar extension \\u003d app.stateMap[\\u0027Quarto\\u0027].lastInput;\\nvar path \\u003d \\u0027?src\\u003d\\u0027 + src + \\u0027\\u0026action\\u003dQUERY\\u0026extension\\u003d\\u0027 + extension;\\n\\nvar res \\u003d curl.run(\\u0027GET\\u0027, app.vars[\\u0027url\\u0027] + path, \\u0027\\u0027, \\n\\tfunction(curlResult) {\\n\\t\\tlog(\\u0027info\\u0027, \\u0027QUERY: [\\u0027 + curlResult + \\u0027]\\u0027);\\n\\t\\ttry {\\n\\t\\t\\tvar qr \\u003d JSON.parse(curlResult);\\n\\t\\t\\tif (qr.result !\\u003d\\u003d \\u0027ERR_QUERY_RESULT\\u0027) {\\n\\t\\t\\t\\tstateExit \\u003d \\u0027E\\u0027;\\n\\t\\t\\t} else if (qr.bedList.length \\u003d\\u003d 0) {\\n\\t\\t\\t\\tapp.vars[\\u0027error\\u0027] \\u003d \\u0027ramal_incorreto.wav\\u0027;\\n\\t\\t\\t\\tstateExit \\u003d \\u0027E\\u0027;\\n\\t\\t\\t} else if (qr.bedList.length \\u003d\\u003d 1) {\\n\\t\\t\\t\\tapp.vars[\\u0027bedId\\u0027] \\u003d qr.bedList[0].bedId;\\n\\t\\t\\t\\tstateExit \\u003d \\u00271\\u0027;\\n\\t\\t\\t} else {\\n\\t\\t\\t\\tvar query \\u003d app.vars[\\u0027query\\u0027];\\n\\t\\t\\t\\tquery.bedList \\u003d qr.bedList;\\n\\t\\t\\t\\tapp.vars[\\u0027query\\u0027] \\u003d query;\\n\\t\\t\\t\\tstateExit \\u003d \\u00272\\u0027;\\n\\t\\t\\t}\\n\\t\\t} catch (e) {\\n\\t\\t\\tlog(\\u0027error\\u0027, e);\\n\\t\\t\\tstateExit \\u003d \\u0027E\\u0027;\\n\\t\\t}\\n\\t}\\n);\\n\",\"x\":1020.0,\"y\":160.0,\"type\":\"SCRIPT\",\"name\":\"Consulta quarto\",\"defaultConnections\":{\"E\":\"Erro\"},\"connections\":{\"1\":\"Verifica matricula\",\"2\":\"Leito\"}},{\"timeout\":5,\"digits\":1,\"stopDigits\":\"\",\"echoType\":\"NO_ECHO\",\"msg\":{\"stopDigits\":\"@\",\"messages\":[{\"type\":\"FILE\",\"value\":\"leito.wav\"}]},\"x\":1200.0,\"y\":160.0,\"type\":\"MULTI_DIGIT\",\"name\":\"Leito\",\"defaultConnections\":{\"T\":\"Verifica leito\",\"D\":\"Verifica leito\"},\"connections\":{}},{\"code\":\"var leito \\u003d app.stateMap[\\u0027Leito\\u0027].lastInput;\\nvar qr \\u003d app.vars[\\u0027query\\u0027];\\nvar found \\u003d false;\\n\\nfor (var i \\u003d 0; i \\u003c qr.bedList.length; i++) {\\n\\tif (leito \\u003d\\u003d\\u003d qr.bedList[i].bedIndex + \\u0027\\u0027) {\\n\\t\\tapp.vars[\\u0027bedId\\u0027] \\u003d qr.bedList[i].bedId;\\n\\t\\tstateExit \\u003d \\u00271\\u0027;\\n\\t\\tfound \\u003d true;\\n\\t\\tbreak;\\n\\t}\\n}\\n\\nif (!found) {\\n\\tapp.vars[\\u0027error\\u0027] \\u003d \\u0027leito_invalido.wav\\u0027;\\n\\tstateExit \\u003d \\u0027E\\u0027;\\n}\\n\",\"x\":1200.0,\"y\":320.0,\"type\":\"SCRIPT\",\"name\":\"Verifica leito\",\"defaultConnections\":{\"E\":\"Erro\"},\"connections\":{\"1\":\"Verifica matricula\"}},{\"timeout\":5,\"digits\":5,\"stopDigits\":\"#\",\"echoType\":\"NO_ECHO\",\"msg\":{\"stopDigits\":\"@\",\"messages\":[{\"type\":\"FILE\",\"value\":\"digite_codigo.wav\"}]},\"x\":20.0,\"y\":240.0,\"type\":\"MULTI_DIGIT\",\"name\":\"Solicita codigo\",\"defaultConnections\":{\"T\":\"Define codigo\",\"D\":\"Define codigo\"},\"connections\":{}},{\"code\":\"stateExit \\u003d (session.getVariable(\\u0027multitone_code\\u0027) \\u003d\\u003d \\u0027RRT\\u0027 || app.vars.askEvent \\u003d\\u003d\\u003d \\u00271\\u0027) ? \\u00271\\u0027 : \\u00272\\u0027;\",\"x\":20.0,\"y\":120.0,\"type\":\"SCRIPT\",\"name\":\"Bootstrap\",\"defaultConnections\":{\"E\":\"\"},\"connections\":{\"1\":\"Solicita codigo\",\"2\":\"Consulta dados\"}},{\"code\":\"session.setVariable(\\u0027multitone_code\\u0027, app.stateMap[\\u0027Solicita codigo\\u0027].lastInput);\\n\",\"x\":20.0,\"y\":360.0,\"type\":\"SCRIPT\",\"name\":\"Define codigo\",\"defaultConnections\":{\"E\":\"Consulta dados\"},\"connections\":{\"1\":\"Consulta dados\"}},{\"timeout\":5,\"digits\":5,\"stopDigits\":\"#\",\"echoType\":\"NO_ECHO\",\"msg\":{\"stopDigits\":\"@\",\"messages\":[{\"type\":\"FILE\",\"value\":\"digite_matricula.wav\"}]},\"x\":1040.0,\"y\":620.0,\"type\":\"MULTI_DIGIT\",\"name\":\"Matricula\",\"defaultConnections\":{\"T\":\"Erro\",\"D\":\"Consulta matricula\"},\"connections\":{}},{\"code\":\"var curl \\u003d new CURL();\\nvar src \\u003d \\u0027URA\\u0027;\\nvar registration \\u003d app.stateMap[\\u0027Matricula\\u0027].lastInput;\\nvar path \\u003d \\u0027?src\\u003d\\u0027 + src + \\u0027\\u0026action\\u003dQUERY_STAFF\\u0026registration\\u003d\\u0027 + registration;\\n\\nvar res \\u003d curl.run(\\u0027GET\\u0027, app.vars[\\u0027url\\u0027] + path, \\u0027\\u0027, \\n\\tfunction(curlResult) {\\n\\t\\tlog(\\u0027info\\u0027, \\u0027QUERY: [\\u0027 + curlResult + \\u0027]\\u0027);\\n\\t\\ttry {\\n\\t\\t\\tvar qr \\u003d JSON.parse(curlResult);\\n\\t\\t\\tif (qr.result !\\u003d\\u003d \\u0027ERR_QUERY_RESULT\\u0027) {\\n\\t\\t\\t    app.vars[\\u0027error\\u0027] \\u003d \\u0027matricula_incorreta.wav\\u0027;\\n\\t\\t\\t\\tstateExit \\u003d \\u0027E\\u0027;\\n\\t\\t\\t} else {\\n\\t\\t\\t    app.vars.staff \\u003d qr.staff.name;\\n\\t\\t\\t\\tstateExit \\u003d \\u00271\\u0027;\\n\\t\\t\\t}\\n\\t\\t} catch (e) {\\n\\t\\t\\tlog(\\u0027error\\u0027, e);\\n\\t\\t\\tstateExit \\u003d \\u0027E\\u0027;\\n\\t\\t}\\n\\t}\\n);\\n\",\"x\":1040.0,\"y\":740.0,\"type\":\"SCRIPT\",\"name\":\"Consulta matricula\",\"defaultConnections\":{\"E\":\"Erro\"},\"connections\":{\"1\":\"Evento\"}},{\"code\":\"var qr \\u003d app.vars[\\u0027query\\u0027];\\nif (app.vars.askRegistration.split(\\u0027,\\u0027).indexOf(qr.codeData.eventId + \\u0027\\u0027) !\\u003d -1) {\\n    stateExit \\u003d \\u00271\\u0027;\\n} else {\\n    stateExit \\u003d \\u0027E\\u0027;\\n}\",\"x\":1040.0,\"y\":460.0,\"type\":\"SCRIPT\",\"name\":\"Verifica matricula\",\"defaultConnections\":{\"E\":\"Evento\"},\"connections\":{\"1\":\"Matricula\"}}]}');

# --------------------------
# --- WEB Sockets Alarms ---
# --------------------------

CREATE TABLE `user_alarm_types` (
  `id_user_alarm_type` int(11) NOT NULL AUTO_INCREMENT,
  `id_user` int(11) NOT NULL,
  `id_alarm_type` int(11) NOT NULL,
  PRIMARY KEY (`id_user_alarm_type`),
  UNIQUE KEY `UNIQUE` (`id_user`,`id_alarm_type`),
  KEY `fk_user_alarm_types_1_idx` (`id_user`),
  KEY `fk_user_alarm_types_2_idx` (`id_alarm_type`),
  CONSTRAINT `fk_user_alarm_types_1` FOREIGN KEY (`id_user`) REFERENCES `users` (`id_user`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_user_alarm_types_2` FOREIGN KEY (`id_alarm_type`) REFERENCES `alarm_types` (`id_alarm_type`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=latin1;

DROP VIEW view_users;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_users` AS select `a`.`id_user` AS `id_user`,`a`.`id_user_rights` AS `id_user_rights`,`a`.`login` AS `login`,`a`.`md5_pwd` AS `md5_pwd`,`a`.`name` AS `name`,`b`.`user_rights` AS `user_rights`,group_concat(distinct `d`.`event_category` order by `d`.`event_category` ASC separator ',') AS `event_categories`,group_concat(distinct `d`.`id_event_category` order by `d`.`id_event_category` ASC separator ',') AS `id_event_categories`,group_concat(distinct `f`.`alarm_type` order by `f`.`alarm_type` ASC separator ',') AS `alarm_types`,group_concat(distinct `f`.`id_alarm_type` order by `f`.`id_alarm_type` ASC separator ',') AS `id_alarm_types`,group_concat(distinct `h`.`id_bed` order by `h`.`id_bed` ASC separator ',') AS `id_beds` from (((((((`users` `a` join `user_rights` `b` on((`a`.`id_user_rights` = `b`.`id_user_rights`))) left join `user_event_categories` `c` on((`a`.`id_user` = `c`.`id_user`))) left join `event_categories` `d` on((`c`.`id_event_category` = `d`.`id_event_category`))) left join `user_alarm_types` `e` on((`a`.`id_user` = `e`.`id_user`))) left join `alarm_types` `f` on((`e`.`id_alarm_type` = `f`.`id_alarm_type`))) left join `user_beds` `g` on((`a`.`id_user` = `g`.`id_user`))) left join `beds` `h` on((`g`.`id_bed` = `h`.`id_bed`))) group by `a`.`id_user`;

# -------------------------
# --- Smart Hospitality ---
# -------------------------
ALTER TABLE `event_types` 
ADD COLUMN `smart_hospitality` VARCHAR(45) NULL AFTER `preferred`,
ADD COLUMN `r5k_dtmf` VARCHAR(1) NULL AFTER `smart_hospitality`,
ADD UNIQUE INDEX `smart_hospitality_UNIQUE` (`smart_hospitality` ASC),
ADD UNIQUE INDEX `r5k_dtmf_UNIQUE` (`r5k_dtmf` ASC);

ALTER TABLE `beds` 
ADD COLUMN `smart_hospitality` VARCHAR(45) NULL AFTER `id_service`,
ADD UNIQUE INDEX `smart_hospitality_UNIQUE` (`smart_hospitality` ASC);

DROP VIEW view_beds;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_beds` AS select `c`.`id_building` AS `id_building`,`c`.`building` AS `building`,`c`.`id_wing` AS `id_wing`,`c`.`wing` AS `wing`,`a`.`id_room` AS `id_room`,`b`.`room` AS `room`,`a`.`id_bed` AS `id_bed`,`a`.`bed` AS `bed`,`a`.`id_sector` AS `id_sector`,`d`.`sector` AS `sector`,`c`.`r4` AS `r4_wing`,`c`.`r5_ext` AS `r5_ext_wing`,`b`.`r4` AS `r4_room`,`b`.`r5_ext` AS `r5_ext_room`,`a`.`r4` AS `r4`,`a`.`r5_ext` AS `r5_ext`,`a`.`id_mv_bed` AS `id_mv_bed`,`a`.`extension` AS `extension`,`a`.`hl7` AS `hl7`,`a`.`smart_hospitality` AS `smart_hospitality`,`a`.`id_reader` AS `id_reader`,`e`.`patient_name` AS `patient_name`,date_format(`e`.`birth_date`,'%d/%m/%Y') AS `birth_date`,`e`.`id_service` AS `id_service`,`e`.`id_mv` AS `id_mv`,`e`.`operations` AS `operations`,`e`.`state` AS `state`,`e`.`c_state` AS `c_state`,`e`.`last_id_mv` AS `last_id_mv`,`e`.`last_operations` AS `last_operations`,`e`.`last_state` AS `last_state`,`e`.`last_c_state` AS `last_c_state`,(select group_concat(concat(`e`.`event_type`,':',`r`.`tap_rule`) order by `e`.`event_type` ASC separator ',') from ((`bed_tap_actions` `x` left join `event_types` `e` on((`e`.`id_event_type` = `x`.`id_event_type`))) left join `tap_rules` `r` on((`r`.`id_tap_rule` = `x`.`id_tap_rule`))) where (`x`.`id_bed` = `a`.`id_bed`) group by `x`.`id_bed`) AS `tap_actions`,(select group_concat(concat(`e`.`event_type`,':',`m`.`msf_rrt_setup`) order by `e`.`event_type` ASC separator ',') from ((`bed_msf_actions` `x` left join `event_types` `e` on((`e`.`id_event_type` = `x`.`id_event_type`))) left join `msf_rrt_setup` `m` on((`m`.`id_msf_rrt_setup` = `x`.`id_msf_rrt_setup`))) where (`x`.`id_bed` = `a`.`id_bed`) group by `x`.`id_bed`) AS `msf_actions` from ((((`beds` `a` join `rooms` `b` on((`a`.`id_room` = `b`.`id_room`))) join `view_wings` `c` on((`b`.`id_wing` = `c`.`id_wing`))) left join `sectors` `d` on((`a`.`id_sector` = `d`.`id_sector`))) left join `services` `e` on((`a`.`id_service` = `e`.`id_service`)));

INSERT INTO `alarm_types` (`id_alarm_type`, `alarm_type`) VALUES ('26', 'Smart Hospitality: servidor UDP');
INSERT INTO `alarm_types` (`id_alarm_type`, `alarm_type`) VALUES ('27', 'Smart Hospitality: mensagem rejeitada');

# -----------------------------------
# --- Consoles: format + dialplan ---
# -----------------------------------
ALTER TABLE `consoles` 
ADD COLUMN `event_format` VARCHAR(45) NOT NULL DEFAULT '$u $w-$r:$b $e' AFTER `volume`;

ALTER TABLE `console_beds` 
ADD COLUMN `extension` VARCHAR(45) NULL AFTER `id_bed`;
ALTER TABLE `console_beds` 
ADD UNIQUE INDEX `UNIQUE_extension` (`extension` ASC, `id_console` ASC);

DROP VIEW view_consoles;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_consoles` AS select `a`.`id_console` AS `id_console`,`a`.`console` AS `console`,`a`.`address` AS `address`,`a`.`web_address` AS `web_address`,`a`.`auto_setup` AS `auto_setup`,`a`.`sip_address` AS `sip_address`,`a`.`sip_user` AS `sip_user`,`a`.`sip_pwd` AS `sip_pwd`,`a`.`volume` AS `volume`,`a`.`event_format` AS `event_format`,group_concat(`c`.`event_category` order by `c`.`event_category` ASC separator ',') AS `event_categories`,group_concat(`c`.`id_event_category` order by `c`.`id_event_category` ASC separator ',') AS `id_event_categories`,(select group_concat(`console_beds`.`id_bed` order by `console_beds`.`id_bed` ASC separator ',') from `console_beds` where (`console_beds`.`id_console` = `a`.`id_console`)) AS `id_beds` from ((`consoles` `a` left join `console_event_categories` `b` on((`a`.`id_console` = `b`.`id_console`))) left join `event_categories` `c` on((`b`.`id_event_category` = `c`.`id_event_category`))) group by `a`.`id_console`;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_console_beds` AS select `a`.`id_console` AS `id_console`,`b`.`building` AS `building`,`b`.`wing` AS `wing`,`b`.`room` AS `room`,`b`.`bed` AS `bed`,`a`.`id_console_bed` AS `id_console_bed`,`a`.`extension` AS `extension`,`c`.`console` AS `console`,`c`.`sip_user` AS `sip_user`,concat(`b`.`r5_ext_wing`,'*',`b`.`r5_ext_room`,'*',`b`.`r5_ext`) AS `rauland_sip_user` from ((`console_beds` `a` join `view_beds` `b` on((`a`.`id_bed` = `b`.`id_bed`))) join `consoles` `c` on((`a`.`id_console` = `c`.`id_console`))) where (concat(`b`.`r5_ext_wing`,'*',`b`.`r5_ext_room`,'*',`b`.`r5_ext`) is not null) order by `a`.`id_console`,`b`.`building`,`b`.`wing`,`b`.`room`,`b`.`bed`;

# ------------------------------------------
# --- Optimization (events / transports) ---
# ------------------------------------------
ALTER TABLE `events` 
ADD COLUMN `handset_attendances` VARCHAR(1024) NULL AFTER `id_service`,
ADD COLUMN `card_attendances` VARCHAR(1024) NULL AFTER `handset_attendances`;
ALTER TABLE `events` 
ADD INDEX `INDEX_handset_attendances` (`handset_attendances` ASC),
ADD INDEX `INDEX_card_attendances` (`card_attendances` ASC);

ALTER TABLE `transports` 
ADD COLUMN `handset_attendances` VARCHAR(1024) NULL AFTER `biohazard`,
ADD COLUMN `handsets` VARCHAR(1024) NULL;
ALTER TABLE `transports` 
ADD INDEX `INDEX_handset_attendances` (`handset_attendances` ASC),
ADD INDEX `INDEX_handsets` (`handsets` ASC);

# -- functions
DELIMITER $$
CREATE DEFINER=`root`@`localhost` FUNCTION `eventCardAttendances`(eventId int) RETURNS varchar(1024) CHARSET latin1
BEGIN

DECLARE ret VARCHAR(1024) DEFAULT NULL;

SELECT GROUP_CONCAT(CONCAT(staff_member,
                    ' (',
                    SEC_TO_TIME(FLOOR(((exit_epoch - enter_epoch) / 1000))),
                    ')')
            SEPARATOR ',') INTO ret
FROM attendances
WHERE id_event = eventId
GROUP BY id_event;

RETURN ret;

END$$

CREATE DEFINER=`root`@`localhost` FUNCTION `eventHandsetAttendances`(eventId int) RETURNS varchar(1024) CHARSET latin1
BEGIN

DECLARE ret VARCHAR(1024) DEFAULT NULL;

SELECT GROUP_CONCAT(result ORDER BY result) INTO ret FROM
(
    SELECT 
        `a`.`id_event` AS `id_event`,
        CONCAT(IFNULL(`h`.`staff_member`, `f`.`handset`),
                ' [',
                `e`.`msf_state`,
                ' ',
                CONVERT( (CASE
                    WHEN (`a`.`id_msf_state` = 1) THEN SEC_TO_TIME(FLOOR(((`a`.`s0_t1` - `b`.`t0`) / 1000)))
                    WHEN (`a`.`id_msf_state` = 2) THEN SEC_TO_TIME(FLOOR(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000)))
                    WHEN (`a`.`id_msf_state` = 3) THEN SEC_TO_TIME(FLOOR(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000)))
                    ELSE ''
                END) USING LATIN1),
                ']') AS `result`
    FROM
        `msf_log` `a`
        JOIN `events` `b` ON `a`.`id_event` = `b`.`id_event`
        JOIN `msf_states` `e` ON `a`.`id_msf_state` = `e`.`id_msf_state`
        JOIN `handsets` `f` ON `a`.`id_handset` = `f`.`id_handset`
        LEFT JOIN `staff_members` `h` ON `a`.`id_staff_member` = `h`.`id_staff_member`
        WHERE a.id_event = eventId
) x GROUP BY id_event;

RETURN ret;

END$$

CREATE DEFINER=`root`@`localhost` FUNCTION `transportHandsetAttendances`(transportId int) RETURNS varchar(1024) CHARSET latin1
BEGIN

DECLARE ret VARCHAR(1024) DEFAULT NULL;

SELECT GROUP_CONCAT(result ORDER BY result) INTO ret FROM 
(    
    SELECT 
		b.id_transport,
        CONCAT(IFNULL(`i`.`staff_member`, `h`.`handset`),
                ' [',
                `g`.`msf_state`,
                ' ',
                CONVERT( (CASE
                    WHEN (`a`.`id_msf_state` = 1) THEN SEC_TO_TIME(FLOOR(((`a`.`s0_t1` - `b`.`t0`) / 1000)))
                    WHEN (`a`.`id_msf_state` = 2) THEN SEC_TO_TIME(FLOOR(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000)))
                    WHEN (`a`.`id_msf_state` = 3) THEN SEC_TO_TIME(FLOOR(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000)))
                    ELSE ''
                END) USING LATIN1),
                ']') AS `result`
    FROM
        `msf_log` `a`
        JOIN `transports` `b` ON `a`.`id_transport` = `b`.`id_transport`
        JOIN `msf_states` `g` ON `a`.`id_msf_state` = `g`.`id_msf_state`
        JOIN `handsets` `h` ON `a`.`id_handset` = `h`.`id_handset`
        LEFT JOIN `staff_members` `i` ON `a`.`id_staff_member` = `i`.`id_staff_member`
	WHERE a.id_transport=transportId
) x
GROUP BY id_transport;

RETURN ret;

END$$

CREATE DEFINER=`root`@`localhost` FUNCTION `transportHandsets`(transportId INT) RETURNS varchar(1024)
BEGIN
DECLARE ret VARCHAR(1024) DEFAULT NULL;

SELECT GROUP_CONCAT(result ORDER BY result) INTO ret FROM
(SELECT id_transport, CONCAT(`h`.`address`, ' (', IFNULL(`i`.`staff_member`, `h`.`handset`), ')') AS `result`
FROM `msf_log` `a`
JOIN `handsets` `h` ON `a`.`id_handset` = `h`.`id_handset`
LEFT JOIN `staff_members` `i` ON `a`.`id_staff_member` = `i`.`id_staff_member`
WHERE id_transport=transportId) AS x GROUP BY id_transport;
        
RETURN ret;
END$$

DELIMITER ;

# -- update new fields using previously created functions
# -- method A: [DEVELOPMENT MACHINE: 5MIN. CHN: TOOK 4200s BEFORE CANCELED AROUND 90% IN THE 1ST QUERY]
# -- UPDATE events SET handset_attendances=eventHandsetAttendances(id_event), card_attendances=eventCardAttendances(id_event);
# -- UPDATE transports SET handset_attendances=transportHandsetAttendances(id_transport), handsets=transportHandsets(id_transport);
# -- method B: [DIRTY & QUICK!]
UPDATE events a
INNER JOIN (
SELECT id_event, GROUP_CONCAT(result ORDER BY result) AS handset_attendances FROM
(
    SELECT 
        `a`.`id_event` AS `id_event`,
        CONCAT(IFNULL(`h`.`staff_member`, `f`.`handset`),
                ' [',
                `e`.`msf_state`,
                ' ',
                CONVERT( (CASE
                    WHEN (`a`.`id_msf_state` = 1) THEN SEC_TO_TIME(FLOOR(((`a`.`s0_t1` - `b`.`t0`) / 1000)))
                    WHEN (`a`.`id_msf_state` = 2) THEN SEC_TO_TIME(FLOOR(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000)))
                    WHEN (`a`.`id_msf_state` = 3) THEN SEC_TO_TIME(FLOOR(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000)))
                    ELSE ''
                END) USING LATIN1),
                ']') AS `result`
    FROM
        `msf_log` `a`
        JOIN `events` `b` ON `a`.`id_event` = `b`.`id_event`
        JOIN `msf_states` `e` ON `a`.`id_msf_state` = `e`.`id_msf_state`
        JOIN `handsets` `f` ON `a`.`id_handset` = `f`.`id_handset`
        LEFT JOIN `staff_members` `h` ON `a`.`id_staff_member` = `h`.`id_staff_member`
) x GROUP BY id_event) b ON a.id_event=b.id_event
SET a.handset_attendances = b.handset_attendances;

UPDATE events a
INNER JOIN (
SELECT id_event, GROUP_CONCAT(CONCAT(staff_member,
                    ' (',
                    SEC_TO_TIME(FLOOR(((exit_epoch - enter_epoch) / 1000))),
                    ')')
            SEPARATOR ',') AS card_attendances
FROM attendances
GROUP BY id_event) b ON a.id_event=b.id_event
SET a.card_attendances = b.card_attendances;

UPDATE transports a 
INNER JOIN (
SELECT id_transport, GROUP_CONCAT(result ORDER BY result) AS handset_attendances FROM 
(    
    SELECT 
		b.id_transport,
        CONCAT(IFNULL(`i`.`staff_member`, `h`.`handset`),
                ' [',
                `g`.`msf_state`,
                ' ',
                CONVERT( (CASE
                    WHEN (`a`.`id_msf_state` = 1) THEN SEC_TO_TIME(FLOOR(((`a`.`s0_t1` - `b`.`t0`) / 1000)))
                    WHEN (`a`.`id_msf_state` = 2) THEN SEC_TO_TIME(FLOOR(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000)))
                    WHEN (`a`.`id_msf_state` = 3) THEN SEC_TO_TIME(FLOOR(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000)))
                    ELSE ''
                END) USING LATIN1),
                ']') AS `result`
    FROM
        `msf_log` `a`
        JOIN `transports` `b` ON `a`.`id_transport` = `b`.`id_transport`
        JOIN `msf_states` `g` ON `a`.`id_msf_state` = `g`.`id_msf_state`
        JOIN `handsets` `h` ON `a`.`id_handset` = `h`.`id_handset`
        LEFT JOIN `staff_members` `i` ON `a`.`id_staff_member` = `i`.`id_staff_member`
) x
GROUP BY id_transport) b ON a.id_transport=b.id_transport
SET a.handset_attendances=b.handset_attendances;

UPDATE transports a
        INNER JOIN
    (SELECT 
        id_transport,
            GROUP_CONCAT(result
                ORDER BY result) AS handsets
    FROM
        (SELECT 
        id_transport,
            CONCAT(`h`.`address`, ' (', IFNULL(`i`.`staff_member`, `h`.`handset`), ')') AS `result`
    FROM
        `msf_log` `a`
    JOIN `handsets` `h` ON `a`.`id_handset` = `h`.`id_handset`
    LEFT JOIN `staff_members` `i` ON `a`.`id_staff_member` = `i`.`id_staff_member`) AS x
    WHERE
        id_transport IS NOT NULL
    GROUP BY id_transport) b ON a.id_transport = b.id_transport 
SET 
    a.handsets = b.handsets;

# -- triggers
DELIMITER $$
CREATE DEFINER=`root`@`localhost` TRIGGER msf_log_after_insert
AFTER INSERT
   ON msf_log FOR EACH ROW

BEGIN

	IF NEW.id_event IS NOT NULL THEN
		UPDATE events SET handset_attendances = eventHandsetAttendances(NEW.id_event) WHERE id_event=NEW.id_event;
    ELSEIF NEW.id_transport IS NOT NULL THEN
		UPDATE transports SET
			handset_attendances = transportHandsetAttendances(NEW.id_transport),
			handsets = transportHandsets(NEW.id_transport)
		WHERE id_transport=NEW.id_transport;
    END IF;

END$$

CREATE DEFINER=`root`@`localhost` TRIGGER msf_log_after_update
AFTER UPDATE
   ON msf_log FOR EACH ROW

BEGIN

	IF NEW.id_event IS NOT NULL THEN
		UPDATE events SET handset_attendances = eventHandsetAttendances(NEW.id_event) WHERE id_event=NEW.id_event;
    ELSEIF NEW.id_transport IS NOT NULL THEN
		UPDATE transports SET
			handset_attendances = transportHandsetAttendances(NEW.id_transport),
			handsets = transportHandsets(NEW.id_transport)
		WHERE id_transport=NEW.id_transport;
    END IF;

END$$

CREATE DEFINER=`root`@`localhost` TRIGGER attendance_after_insert
AFTER INSERT
   ON attendances FOR EACH ROW

BEGIN

	UPDATE events SET card_attendances = eventCardAttendances(NEW.id_event) WHERE id_event=NEW.id_event;

END$$

CREATE DEFINER=`root`@`localhost` TRIGGER attendance_after_update
AFTER UPDATE
   ON attendances FOR EACH ROW

BEGIN

	UPDATE events SET card_attendances = eventCardAttendances(NEW.id_event) WHERE id_event=NEW.id_event;

END$$

DELIMITER ;

# -- update views
DROP VIEW view_events;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_events` AS select `a`.`id_event` AS `id_event`,`d`.`event_category` AS `event_category`,`d`.`id_event_category` AS `id_event_category`,`a`.`id_event_type` AS `id_event_type`,`a`.`id_bed` AS `id_bed`,`a`.`t0` AS `t0`,`es0`.`event_source` AS `t0_event_source`,`a`.`t0_event_source` AS `id_t0_event_source`,`a`.`t0_event_data` AS `t0_event_data`,`a`.`t1` AS `t1`,`es1`.`event_source` AS `t1_event_source`,`a`.`t1_event_source` AS `id_t1_event_source`,`a`.`t1_event_data` AS `t1_event_data`,`a`.`t2` AS `t2`,`es2`.`event_source` AS `t2_event_source`,`a`.`t2_event_source` AS `id_t2_event_source`,`a`.`t2_event_data` AS `t2_event_data`,`a`.`cancel_reason` AS `cancel_reason`,`b`.`event_type` AS `event_type`,`c`.`id_building` AS `id_building`,`c`.`building` AS `building`,`c`.`id_wing` AS `id_wing`,`c`.`wing` AS `wing`,`c`.`id_room` AS `id_room`,`c`.`room` AS `room`,`c`.`bed` AS `bed`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`a`.`t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t1_date`,date_format(from_unixtime((`a`.`t2` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t2_date`,`a`.`response_time` AS `response_time`,`a`.`activity_time` AS `activity_time`,`a`.`total_time` AS `total_time`,concat('',sec_to_time(`a`.`response_time`)) AS `response`,concat('',sec_to_time(`a`.`activity_time`)) AS `activity`,concat('',sec_to_time(`a`.`total_time`)) AS `total`,`a`.`handset_attendances` AS `handset_attendances`,`a`.`card_attendances` AS `card_attendances` from ((((((`events` `a` join `event_types` `b` on((`a`.`id_event_type` = `b`.`id_event_type`))) join `view_beds` `c` on((`a`.`id_bed` = `c`.`id_bed`))) join `event_categories` `d` on((`b`.`id_event_category` = `d`.`id_event_category`))) join `event_sources` `es0` on((`a`.`t0_event_source` = `es0`.`id_event_source`))) left join `event_sources` `es1` on((`a`.`t1_event_source` = `es1`.`id_event_source`))) left join `event_sources` `es2` on((`a`.`t2_event_source` = `es2`.`id_event_source`)));
DROP VIEW view_transports;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_transports` AS select `a`.`id_transport` AS `id_transport`,`a`.`id_patient` AS `id_patient`,`a`.`patient_name` AS `patient_name`,`a`.`requester_name` AS `requester_name`,`b`.`transport_type` AS `transport_type`,`c`.`transport_reason` AS `transport_reason`,`a`.`id_transport_type` AS `id_transport_type`,`a`.`id_transport_reason` AS `id_transport_reason`,`a`.`t0` AS `t0`,`a`.`priority` AS `priority`,`a`.`biohazard` AS `biohazard`,`es0`.`event_source` AS `t0_event_source`,`a`.`t0_event_source` AS `id_t0_event_source`,`a`.`t0_event_data` AS `t0_event_data`,`a`.`t1` AS `t1`,`es1`.`event_source` AS `t1_event_source`,`a`.`t1_event_source` AS `id_t1_event_source`,`a`.`t1_event_data` AS `t1_event_data`,`a`.`t2` AS `t2`,`es2`.`event_source` AS `t2_event_source`,`a`.`t2_event_source` AS `id_t2_event_source`,`a`.`t2_event_data` AS `t2_event_data`,`a`.`t3` AS `t3`,`es3`.`event_source` AS `t3_event_source`,`a`.`t3_event_source` AS `id_t3_event_source`,`a`.`t3_event_data` AS `t3_event_data`,`a`.`t4` AS `t4`,`es4`.`event_source` AS `t4_event_source`,`a`.`t4_event_source` AS `id_t4_event_source`,`a`.`t4_event_data` AS `t4_event_data`,`a`.`cancel_reason` AS `cancel_reason`,`d`.`id_building` AS `id_building0`,`d`.`building` AS `building0`,`d`.`id_wing` AS `id_wing0`,`d`.`wing` AS `wing0`,`d`.`room` AS `room0`,`d`.`bed` AS `bed0`,`d`.`id_sector` AS `id_sector0`,`d`.`sector` AS `sector0`,`e`.`id_building` AS `id_building1`,`e`.`building` AS `building1`,`e`.`id_wing` AS `id_wing1`,`e`.`wing` AS `wing1`,`e`.`room` AS `room1`,`e`.`bed` AS `bed1`,`e`.`id_sector` AS `id_sector1`,`e`.`sector` AS `sector1`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`a`.`t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t1_date`,date_format(from_unixtime((`a`.`t2` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t2_date`,date_format(from_unixtime((`a`.`t3` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t3_date`,date_format(from_unixtime((`a`.`t4` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t4_date`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y') AS `t0_day`,date_format(from_unixtime((`a`.`t0` / 1000)),'%H:%i:%s') AS `t0_time`,if((date_format(from_unixtime((`a`.`t0` / 1000)),'%H:%i:%s') between '07:00:00' and '18:59:59'),0,1) AS `shift`,`a`.`allocation_time` AS `allocation_time`,`a`.`accept_time` AS `accept_time`,`a`.`response_time` AS `response_time`,`a`.`activity_time` AS `activity_time`,`a`.`total_time` AS `total_time`,concat('',sec_to_time(`a`.`allocation_time`)) AS `allocation`,concat('',sec_to_time(`a`.`accept_time`)) AS `accept`,concat('',sec_to_time(`a`.`response_time`)) AS `response`,concat('',sec_to_time(`a`.`activity_time`)) AS `activity`,concat('',sec_to_time(`a`.`total_time`)) AS `total`,`a`.`handsets` AS `handsets`,`a`.`handset_attendances` AS `handset_attendances` from (((((((((`transports` `a` join `transport_types` `b` on((`a`.`id_transport_type` = `b`.`id_transport_type`))) join `transport_reasons` `c` on((`a`.`id_transport_reason` = `c`.`id_transport_reason`))) join `view_beds` `d` on((`a`.`id_bed0` = `d`.`id_bed`))) join `view_beds` `e` on((`a`.`id_bed1` = `e`.`id_bed`))) join `event_sources` `es0` on((`a`.`t0_event_source` = `es0`.`id_event_source`))) left join `event_sources` `es1` on((`a`.`t1_event_source` = `es1`.`id_event_source`))) left join `event_sources` `es2` on((`a`.`t2_event_source` = `es2`.`id_event_source`))) left join `event_sources` `es3` on((`a`.`t3_event_source` = `es3`.`id_event_source`))) left join `event_sources` `es4` on((`a`.`t4_event_source` = `es4`.`id_event_source`)));

# -------------------------
# --- CHN / H9J changes ---
# -------------------------

# -- default label location
DROP VIEW IF EXISTS view_rooms;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_rooms` AS select `a`.`id_room` AS `id_room`,`a`.`id_wing` AS `id_wing`,`a`.`room` AS `room`,`a`.`r4` AS `r4`,`a`.`r5_ext` AS `r5_ext`,count(`b`.`id_bed`) AS `beds` from (`rooms` `a` join `beds` `b` on((`a`.`id_room` = `b`.`id_room`))) group by `a`.`id_room`;
DROP VIEW view_beds;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_beds` AS select `c`.`id_building` AS `id_building`,`c`.`building` AS `building`,`c`.`id_wing` AS `id_wing`,`c`.`wing` AS `wing`,`a`.`id_room` AS `id_room`,`b`.`room` AS `room`,`b`.`beds` AS `beds`,`a`.`id_bed` AS `id_bed`,`a`.`bed` AS `bed`,`a`.`id_sector` AS `id_sector`,`d`.`sector` AS `sector`,`c`.`r4` AS `r4_wing`,`c`.`r5_ext` AS `r5_ext_wing`,`b`.`r4` AS `r4_room`,`b`.`r5_ext` AS `r5_ext_room`,`a`.`r4` AS `r4`,`a`.`r5_ext` AS `r5_ext`,`a`.`id_mv_bed` AS `id_mv_bed`,`a`.`extension` AS `extension`,`a`.`hl7` AS `hl7`,`a`.`smart_hospitality` AS `smart_hospitality`,`a`.`id_reader` AS `id_reader`,`e`.`patient_name` AS `patient_name`,date_format(`e`.`birth_date`,'%d/%m/%Y') AS `birth_date`,`e`.`id_service` AS `id_service`,`e`.`id_mv` AS `id_mv`,`e`.`operations` AS `operations`,`e`.`state` AS `state`,`e`.`c_state` AS `c_state`,`e`.`last_id_mv` AS `last_id_mv`,`e`.`last_operations` AS `last_operations`,`e`.`last_state` AS `last_state`,`e`.`last_c_state` AS `last_c_state`,(select group_concat(concat(`e`.`event_type`,':',`r`.`tap_rule`) order by `e`.`event_type` ASC separator ',') from ((`bed_tap_actions` `x` left join `event_types` `e` on((`e`.`id_event_type` = `x`.`id_event_type`))) left join `tap_rules` `r` on((`r`.`id_tap_rule` = `x`.`id_tap_rule`))) where (`x`.`id_bed` = `a`.`id_bed`) group by `x`.`id_bed`) AS `tap_actions`,(select group_concat(concat(`e`.`event_type`,':',`m`.`msf_rrt_setup`) order by `e`.`event_type` ASC separator ',') from ((`bed_msf_actions` `x` left join `event_types` `e` on((`e`.`id_event_type` = `x`.`id_event_type`))) left join `msf_rrt_setup` `m` on((`m`.`id_msf_rrt_setup` = `x`.`id_msf_rrt_setup`))) where (`x`.`id_bed` = `a`.`id_bed`) group by `x`.`id_bed`) AS `msf_actions` from ((((`beds` `a` join `view_rooms` `b` on((`a`.`id_room` = `b`.`id_room`))) join `view_wings` `c` on((`b`.`id_wing` = `c`.`id_wing`))) left join `sectors` `d` on((`a`.`id_sector` = `d`.`id_sector`))) left join `services` `e` on((`a`.`id_service` = `e`.`id_service`)));

# -- grid settings / user
ALTER TABLE `users` 
ADD COLUMN `preferences` TEXT NULL AFTER `name`;
DROP VIEW view_users;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_users` AS select `a`.`id_user` AS `id_user`,`a`.`id_user_rights` AS `id_user_rights`,`a`.`login` AS `login`,`a`.`md5_pwd` AS `md5_pwd`,`a`.`name` AS `name`,`a`.`preferences` AS `preferences`,`b`.`user_rights` AS `user_rights`,group_concat(distinct `d`.`event_category` order by `d`.`event_category` ASC separator ',') AS `event_categories`,group_concat(distinct `d`.`id_event_category` order by `d`.`id_event_category` ASC separator ',') AS `id_event_categories`,group_concat(distinct `f`.`alarm_type` order by `f`.`alarm_type` ASC separator ',') AS `alarm_types`,group_concat(distinct `f`.`id_alarm_type` order by `f`.`id_alarm_type` ASC separator ',') AS `id_alarm_types`,group_concat(distinct `h`.`id_bed` order by `h`.`id_bed` ASC separator ',') AS `id_beds` from (((((((`users` `a` join `user_rights` `b` on((`a`.`id_user_rights` = `b`.`id_user_rights`))) left join `user_event_categories` `c` on((`a`.`id_user` = `c`.`id_user`))) left join `event_categories` `d` on((`c`.`id_event_category` = `d`.`id_event_category`))) left join `user_alarm_types` `e` on((`a`.`id_user` = `e`.`id_user`))) left join `alarm_types` `f` on((`e`.`id_alarm_type` = `f`.`id_alarm_type`))) left join `user_beds` `g` on((`a`.`id_user` = `g`.`id_user`))) left join `beds` `h` on((`g`.`id_bed` = `h`.`id_bed`))) group by `a`.`id_user`;

# -- start transport text application
UPDATE text_applications SET id_text_application = id_text_application * 10 WHERE id_text_application > 2;
INSERT INTO text_applications (id_text_application, text_application) VALUES (3, 'Início de transporte');
UPDATE text_applications SET id_text_application = id_text_application / 10 + 1 WHERE id_text_application > 10;

# -- CHN UPDATED

# -- transport pause
ALTER TABLE `handsets` 
ADD COLUMN `pause_limit` BIGINT NULL AFTER `login_time`;
DROP VIEW view_handsets;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_handsets` AS select `a`.`id_handset` AS `id_handset`,`a`.`address` AS `address`,`a`.`handset` AS `handset`,concat(`a`.`handset`,' (',`a`.`address`,')') AS `handset_desc`,`a`.`alarm_battery_level` AS `alarm_battery_level`,`a`.`alarm_signal_errors` AS `alarm_signal_errors`,`a`.`check_interval` AS `check_interval`,`a`.`id_msf_alarm_setup` AS `id_msf_alarm_setup`,`a`.`check_time` AS `check_time`,date_format(from_unixtime(((`a`.`check_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `check_date`,concat('',sec_to_time((unix_timestamp(now()) - ((`a`.`check_time` / 1000) DIV 1)))) AS `check_elapsed`,`a`.`battery` AS `battery`,`a`.`charging` AS `charging`,`a`.`rpn0` AS `rpn0`,`a`.`rssi0` AS `rssi0`,`a`.`rpn1` AS `rpn1`,`a`.`rssi1` AS `rssi1`,`a`.`rpn2` AS `rpn2`,`a`.`rssi2` AS `rssi2`,`a`.`rpn3` AS `rpn3`,`a`.`rssi3` AS `rssi3`,`a`.`rpn4` AS `rpn4`,`a`.`rssi4` AS `rssi4`,group_concat(`c`.`broadcast_group` order by `c`.`broadcast_group` ASC separator ',') AS `group_list`,group_concat(`c`.`id_broadcast_group` order by `c`.`broadcast_group` ASC separator ',') AS `group_ids`,group_concat(`c`.`transport` order by `c`.`broadcast_group` ASC separator ',') AS `group_transports`,`a`.`login_time` AS `login_time`,`a`.`pause_limit` AS `pause_limit`,concat('',sec_to_time((((`a`.`pause_limit` / 1000) DIV 1) - unix_timestamp(now())))) AS `pause_remaining`,if((sum(`c`.`transport`) > 0),TRUE,FALSE) AS `has_transport`,date_format(from_unixtime(((`a`.`login_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `login_date`,`d`.`id_staff_member` AS `id_staff_member`,`d`.`registration` AS `registration`,`d`.`staff_member` AS `staff_member` from (((`handsets` `a` left join `handset_groups` `b` on((`a`.`id_handset` = `b`.`id_handset`))) left join `broadcast_groups` `c` on((`b`.`id_broadcast_group` = `c`.`id_broadcast_group`))) left join `staff_members` `d` on((`a`.`id_staff_member` = `d`.`id_staff_member`))) group by `a`.`id_handset`;
UPDATE text_applications SET id_text_application = 6 WHERE id_text_application = 5;
INSERT INTO text_applications (id_text_application, text_application) VALUES (5, 'Pausa de transporte');

# -- event remarks
INSERT INTO text_applications (id_text_application, text_application) VALUES (7, 'Observações de evento');
ALTER TABLE `events` 
ADD COLUMN `remarks` VARCHAR(255) NULL AFTER `card_attendances`;
ALTER TABLE `events` 
ADD INDEX `INDEX_remarks` (`remarks` ASC);
DROP VIEW view_events;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_events` AS select `a`.`id_event` AS `id_event`,`d`.`event_category` AS `event_category`,`d`.`id_event_category` AS `id_event_category`,`a`.`id_event_type` AS `id_event_type`,`a`.`id_bed` AS `id_bed`,`a`.`t0` AS `t0`,`es0`.`event_source` AS `t0_event_source`,`a`.`t0_event_source` AS `id_t0_event_source`,`a`.`t0_event_data` AS `t0_event_data`,`a`.`t1` AS `t1`,`es1`.`event_source` AS `t1_event_source`,`a`.`t1_event_source` AS `id_t1_event_source`,`a`.`t1_event_data` AS `t1_event_data`,`a`.`t2` AS `t2`,`es2`.`event_source` AS `t2_event_source`,`a`.`t2_event_source` AS `id_t2_event_source`,`a`.`t2_event_data` AS `t2_event_data`,`a`.`cancel_reason` AS `cancel_reason`,`a`.`remarks` AS `remarks`,`b`.`event_type` AS `event_type`,`c`.`id_building` AS `id_building`,`c`.`building` AS `building`,`c`.`id_wing` AS `id_wing`,`c`.`wing` AS `wing`,`c`.`id_room` AS `id_room`,`c`.`room` AS `room`,`c`.`bed` AS `bed`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`a`.`t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t1_date`,date_format(from_unixtime((`a`.`t2` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t2_date`,`a`.`response_time` AS `response_time`,`a`.`activity_time` AS `activity_time`,`a`.`total_time` AS `total_time`,concat('',sec_to_time(`a`.`response_time`)) AS `response`,concat('',sec_to_time(`a`.`activity_time`)) AS `activity`,concat('',sec_to_time(`a`.`total_time`)) AS `total`,`a`.`handset_attendances` AS `handset_attendances`,`a`.`card_attendances` AS `card_attendances` from ((((((`events` `a` join `event_types` `b` on((`a`.`id_event_type` = `b`.`id_event_type`))) join `view_beds` `c` on((`a`.`id_bed` = `c`.`id_bed`))) join `event_categories` `d` on((`b`.`id_event_category` = `d`.`id_event_category`))) join `event_sources` `es0` on((`a`.`t0_event_source` = `es0`.`id_event_source`))) left join `event_sources` `es1` on((`a`.`t1_event_source` = `es1`.`id_event_source`))) left join `event_sources` `es2` on((`a`.`t2_event_source` = `es2`.`id_event_source`)));

# -- chn v5
INSERT INTO `mv_events` (`id_mv_event`, `mv_event`) VALUES ('17', 'Aguardando retorno de pós-limpeza');

# -- transport query corrections
DROP VIEW view_msf_log2;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_msf_log2` AS select `a`.`id_msf_log` AS `id_msf_log`,`a`.`id_transport` AS `id_transport`,`b`.`id_patient` AS `id_patient`,`b`.`patient_name` AS `patient_name`,`b`.`requester_name` AS `requester_name`,`a`.`id_msf` AS `id_msf`,`a`.`id_handset` AS `id_handset`,`a`.`id_msf_state` AS `id_msf_state`,`a`.`s0_t0` AS `s0_t0`,`a`.`s0_t1` AS `s0_t1`,`a`.`s1_t0` AS `s1_t0`,`a`.`s1_t1` AS `s1_t1`,`a`.`s2_t0` AS `s2_t0`,`a`.`s2_t1` AS `s2_t1`,(((`a`.`s0_t1` - `b`.`t0`) / 1000) DIV 1) AS `s0_elapsed`,(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000) DIV 1) AS `s1_elapsed`,(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000) DIV 1) AS `s2_elapsed`,sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) AS `s0_elapsed_fmt`,sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) AS `s1_elapsed_fmt`,sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) AS `s2_elapsed_fmt`,date_format(from_unixtime((`a`.`s0_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s0_date`,date_format(from_unixtime((`a`.`s1_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s1_date`,date_format(from_unixtime((`a`.`s2_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s2_date`,`b`.`t0` AS `t0`,date_format(from_unixtime((`b`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`b`.`t0` / 1000)),'%H:%i:%s') AS `t0_time`,if((date_format(from_unixtime((`b`.`t0` / 1000)),'%H:%i:%s') between '07:00:00' and '18:59:59'),0,1) AS `shift`,`b`.`id_transport_type` AS `id_transport_type`,`c`.`transport_type` AS `transport_type`,`b`.`id_transport_reason` AS `id_transport_reason`,`d`.`transport_reason` AS `transport_reason`,`e`.`id_building` AS `id_building0`,`e`.`building` AS `building0`,`e`.`id_wing` AS `id_wing0`,`e`.`wing` AS `wing0`,`e`.`room` AS `room0`,`e`.`bed` AS `bed0`,`e`.`sector` AS `sector0`,`e`.`id_sector` AS `id_sector0`,`f`.`id_building` AS `id_building1`,`f`.`building` AS `building1`,`f`.`id_wing` AS `id_wing1`,`f`.`wing` AS `wing1`,`f`.`room` AS `room1`,`f`.`bed` AS `bed1`,`f`.`sector` AS `sector1`,`f`.`id_sector` AS `id_sector1`,`g`.`msf_state` AS `msf_state`,`h`.`handset` AS `handset`,`h`.`address` AS `address`,concat(`h`.`address`,' (',ifnull(`i`.`staff_member`,`h`.`handset`),')') AS `handset_result`,concat(ifnull(`i`.`staff_member`,`h`.`handset`),' [',`g`.`msf_state`,' ',convert((case when (`a`.`id_msf_state` = 1) then sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) when (`a`.`id_msf_state` = 2) then sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) when (`a`.`id_msf_state` = 3) then sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) else '' end) using latin1),']') AS `result`,`i`.`id_staff_member` AS `id_staff_member`,`i`.`registration` AS `registration`,`i`.`staff_member` AS `staff_member`,`i`.`transport` AS `transport`,if(((`b`.`t4_event_source` = 7) or ((`b`.`t4_event_source` = 5) and isnull(`b`.`cancel_reason`))),TRUE,FALSE) AS `transport_finished` from ((((((((`msf_log` `a` join `transports` `b` on((`a`.`id_transport` = `b`.`id_transport`))) join `transport_types` `c` on((`b`.`id_transport_type` = `c`.`id_transport_type`))) join `transport_reasons` `d` on((`b`.`id_transport_reason` = `d`.`id_transport_reason`))) join `view_beds` `e` on((`b`.`id_bed0` = `e`.`id_bed`))) join `view_beds` `f` on((`b`.`id_bed1` = `f`.`id_bed`))) join `msf_states` `g` on((`a`.`id_msf_state` = `g`.`id_msf_state`))) join `handsets` `h` on((`a`.`id_handset` = `h`.`id_handset`))) left join `staff_members` `i` on((`a`.`id_staff_member` = `i`.`id_staff_member`)));

# -- BEFORE FORK (H9J v6)

# -- scriptable text applications
ALTER TABLE text_applications 
ADD COLUMN code TEXT NULL;

ALTER TABLE text_calls
ADD COLUMN arguments TEXT NULL,
DROP COLUMN `locations`,
DROP COLUMN `event_types`;

# -- id_text_application, text_application, code
UPDATE text_applications SET text_application = 'Consulta eventos', 
code = 'var pkgts = com.sh.multitone.server.spectralink.textservice;\nimportPackage(pkgts);\ndefineClass(Menu);\ndefineClass(MenuQuery);\ndefineClass(ItemAction);\ndefineClass(ActionItem);\ndefineClass(DisplayText);\ndefineClass(Prompt);\nvar pkgutil = com.sh.multitone.server.util;\nimportPackage(pkgutil);\n\nvar locations = null;\nvar etypes = null;\ntry {\n    if (ARGS != null) {\n    	if (ARGS.hasOwnProperty(\"locations\") && Array.isArray(ARGS.locations)) {\n    		locations = ARGS.locations;\n    	}\n    	if (ARGS.hasOwnProperty(\"eventTypes\") && Array.isArray(ARGS.eventTypes)) {\n    		etypes = ARGS.eventTypes;\n    	}	\n    }\n} catch (e) {\n	LOG.error(e);\n}\n\nTS.sendMenu(buildApplication());\n\nfunction buildApplication() {		\n	var mqo = {\n		query: function(menu) {\n			var iao = {\n				execute: function(menu, item) {\n					menu.doQuery();\n					TS.sendMenu(menu);\n				}\n			}\n			var ia = new JavaAdapter(pkgts.ItemAction, iao);\n			var refresh = new ActionItem(\"[Atualizar]\", null, ia);\n			menu.addItem(refresh);\n			\n			var events = getAllEvents();\n			var categories = getValidCategories();\n			categories.forEach(function(category) {\n				var count = \" \" + getCategoryCount(events, category.id_event_category);\n				var remaining = TS.ITEM_LENGTH - count.length;\n				var text = leftPad(category.event_category, remaining) + count;\n				var iao = {\n					execute: function(menu, item) {\n						var category = item.data;\n						TS.sendMenu(buildEventTypeMenu(menu, category.id_event_category));\n					}\n				}\n				var ia = new JavaAdapter(pkgts.ItemAction, iao);\n				var item = new ActionItem(text, category, ia);\n				menu.addItem(item);\n			});\n		}\n	}\n	var mq = new JavaAdapter(pkgts.MenuQuery, mqo);\n	var menu = new Menu(TS, null, mq);\n	menu.doQuery();\n	return menu;\n}\n\nfunction buildEventTypeMenu(parent, category) {\n	var mqo = {\n		query: function(menu) {\n			var events = getAllEvents();\n			var eventTypes = getEventTypes(events, category);\n			eventTypes.forEach(function(eventType) {\n				var count = \" \" + getEventTypesCount(events, eventType.get(\"id_event_type\"));\n				var remaining = TS.ITEM_LENGTH - count.length;\n				var text = leftPad(eventType.get(\"event_type\"), remaining) + count;\n				var iao = {\n					execute: function(menu, item) {\n						TS.sendMenu(buildBedsMenu(menu, eventType.get(\"id_event_type\")));\n					}\n				}\n				var ia = new JavaAdapter(pkgts.ItemAction, iao);\n				var item = new ActionItem(text, eventType, ia);\n				menu.addItem(item);\n			});\n		}\n	}\n	var mq = new JavaAdapter(pkgts.MenuQuery, mqo);\n	var menu = new Menu(TS, parent, mq);\n	menu.doQuery();\n	return menu;\n}\n\nfunction buildBedsMenu(parent, eventType) {\n	var mqo = {\n		query: function(menu) {\n			var events = getAllEvents();\n			var eventsByType = getEvents(events, eventType);\n			eventsByType.forEach(function(event) {\n				var bed = event.get(\"bed\");\n				var time = \" \" + event.get(\"elapsed_t2_short\");					\n				var remaining = TS.ITEM_LENGTH - time.length;\n				var room = bed.getRoom();\n				var text = leftPad(room, remaining) + time;\n				var iao = {\n					execute: function(menu, item) {\n						var event = item.data;\n						var eventType = event.get(\"event_type\");\n						var bed = event.get(\"bed\");\n						var text = eventType.getEventType() + \" \" + \n										bed.getBuilding() + \" \" +  \n										bed.getWing() + \" \" +\n										bed.getRoom() + \" \" + \n										bed.getBed() + \" \" + \n										event.get(\"elapsed_t2\");\n						var dt = new DisplayText(menu, text);\n						var iao = {\n							execute: function(menu, item) {\n								TS.sendMenu(menu);\n							}\n						}\n						var ia = new JavaAdapter(pkgts.ItemAction, iao);\n						dt.setAction(\"ok\", ia);\n						TS.sendDisplay(dt);\n					}\n				}\n				var ia = new JavaAdapter(pkgts.ItemAction, iao);\n				var item = new ActionItem(text, event, ia);\n				menu.addItem(item);\n			});\n		}\n	}\n	var mq = new JavaAdapter(pkgts.MenuQuery, mqo);\n	var menu = new Menu(TS, parent, mq);\n	menu.doQuery();\n	return menu;\n}\n\nfunction leftPad(s, len) {\n	var pad = \" \".repeat(len);\n	s = s.substring(0, Math.min(len, s.length()));\n	s = (s + pad).substring(0, len);\n	return s;\n}\n\nfunction findItem(array, item) {\n	for (var i = 0; i < array.length; i++) {\n		LOG.debug(\"testing {} = {}\", array[i], item);\n		if (parseInt(array[i]) == parseInt(item)) {\n			LOG.debug(\"FOUND\");\n			return true;\n		}\n	}\n	return false;\n}\n\nfunction getCategoryCount(events, idCategory) {\n	var count = 0;\n		events.forEach(function(e) {\n			if (locations!= null && !findItem(locations, e.get(\"bed\").getIdBed())) return;\n			if (etypes!= null && !findItem(etypes, e.get(\"event_type\").getIdEventType())) return;\n			if (e.get(\"event_type\").getIdEventCategory() == idCategory) count++;\n		});\n	return count;\n}\n\nfunction getEventTypes(events, idCategory) {\n	var list = [];\n	events.forEach(function(e) {\n		if (locations != null && !findItem(locations, e.get(\"bed\").getIdBed())) return;\n		var et = e.get(\"event_type\");\n		if (etypes != null && !findItem(etypes, et.getIdEventType())) return;\n		if (et.getIdEventCategory() == idCategory && !list.some(function(etype) {\n															return (etype.getIdEventType() == et.getIdEventType());\n														})) {\n			list.push(et);\n		}\n	});\n	return list;\n}\n\nfunction getEventTypesCount(events, idEventType) {\n	var count = 0;\n	events.forEach(function(e) {\n		if (locations != null && !findItem(locations, e.get(\"bed\").getIdBed())) return;\n		if (e.get(\"event_type\").getIdEventType() == idEventType) count++;\n	});\n	return count;\n}\n\nfunction getEvents(events, idEventType) {\n	var list = [];\n	events.forEach(function(e) {\n		if (locations != null && !findItem(locations, e.get(\"bed\").getIdBed())) return;\n		var et = e.get(\"event_type\");\n		if (et.getIdEventType() != idEventType) return;\n		list.push(e);\n	});\n	return list;\n}\n\nfunction getAllEvents() {\n    var list = [];\n    var events = EVENTS.toModelListUnsafe();\n    for (var i = 0; i < events.size(); i++) {\n        list.push(events.get(i));\n    }\n    return list;\n}\n\nfunction getValidCategories() {\n	var con = null;\n	var ps = null;\n	var r = null;\n	\n	try {\n		con = Tools.getCon();\n		var q = \"SELECT id_event_category, event_category AS event_category FROM view_event_categories\";\n		if (etypes !== null) {\n			q+= \" WHERE id_event_type IN (\" + etypes.join() + \")\";\n		}\n		q += \" GROUP BY id_event_category ORDER BY event_category\";\n		ps = con.prepareStatement(q);			\n		LOG.debug(Tools.stripObject(ps));\n		r = ps.executeQuery();\n		var categories = [];\n		while (r.next()) {\n			categories.push({\n				id_event_category: r.getInt(\"id_event_category\"),\n				event_category: r.getString(\"event_category\")\n			});\n		}\n		return categories;\n	} catch (e) {\n		LOG.error(e);\n		return null;\n	} finally {\n		DbUtils.closeQuietly(con, ps, r);\n	}				\n}\n\n'
WHERE id_text_application = 1;
UPDATE text_applications SET text_application = 'Login ramal', 
code = 'var pkg = com.sh.multitone.server.spectralink.textservice;\nimportPackage(pkg);\ndefineClass(Prompt);\nvar login = RRT.getCurrentLogin(TS.from);\nvar po = {\n    text: function(text) {\n		LOG.info(\"[{}] LOGIN: [{}]\", TS.from, text);\n		var display = \"\";\n		if (login !== null && text.isEmpty()) {\n			if (RRT.logoutHandset(TS.from)) {\n				display = \"[\" + login.getStaff() + \"]: logout realizado com sucesso\";\n				RRT.handsetLogin(TS.from, null);\n			} else {\n				display = \"[\" + login.getStaff() + \"]: falha ao realizar logout\";\n			}\n		} else {\n			var newLogin = RRT.loginHandset(TS.from, text);\n			if (newLogin === null) {\n				display = \"Falha ao realizar login\";\n			} else {\n				display = \"[\" + newLogin.getStaff() + \"]: login realizado com sucesso\";\n				RRT.handsetLogin(TS.from, newLogin.getIdStaff());\n			}\n		}\n		var dt = TS.getFinalMessage(display);\n		TS.sendDisplay(dt);\n    }\n}\nvar prompt = new JavaAdapter(pkg.Prompt, po);\nprompt.prompt = login === null ? \"Informe o login\" : \n            \"[\" + login.getStaff() + \"] Informe o novo login ou em branco para logout\";\nprompt.mode = \"numeric\";\nTS.sendPrompt(prompt);\n'
WHERE id_text_application = 2;
UPDATE text_applications SET text_application = 'Iniciar tarefa', 
code = 'defineClass(com.sh.multitone.server.spectralink.textservice.DisplayText);\nvar transport = false;\ntry {\n    transport = ARGS.transport;\n} catch (e) {\n    LOG.error(e);\n}\nvar response = RRT.handsetStart(TS.from, transport === true);\nLOG.debug(\"{}:{}\", TS.from, response);\nvar  dt = TS.getFinalMessage(response);\nTS.sendDisplay(dt);'
WHERE id_text_application = 3;
UPDATE text_applications SET text_application = 'Finalizar tarefa', 
code = 'defineClass(com.sh.multitone.server.spectralink.textservice.DisplayText);\nvar transport = false;\ntry {\n    transport = ARGS.transport;\n} catch (e) {\n    LOG.error(e);\n}\nvar response = RRT.handsetFinish(TS.from, true);\nLOG.debug(\"{}:{}\", TS.from, response);\nvar dt = TS.getFinalMessage(response);\nTS.sendDisplay(dt);'
WHERE id_text_application = 4;
UPDATE text_applications SET text_application = 'Pausa de transporte', 
code = 'var pkg = com.sh.multitone.server.spectralink.textservice;\nimportPackage(pkg);\ndefineClass(Menu);\ndefineClass(MenuQuery);\ndefineClass(ItemAction);\ndefineClass(ActionItem);\ndefineClass(DisplayText);\n\nvar current = RRT.getTransportPauseLimit(TS.from);\nLOG.debug(\'[\' + TS.from + \':\' + current + \']\');\n\nvar time = [ 30, 60, 90, 120, 150, 180 ];\ntry {\n    var now = new Date();\n    var t0 = parseTime(ARGS.dayStart);\n    var t1 = parseTime(ARGS.dayEnd);\n    var d0 = new Date(now.getFullYear(), now.getMonth(), now.getDate(), t0.h, t0.m);\n    var d1 = new Date(now.getFullYear(), now.getMonth(), now.getDate(), t1.h, t1.m);\n    if (now < d0 || now > d1) {\n        time = ARGS.nightMinutes;\n    } else {\n        time = ARGS.dayMinutes;\n    }\n} catch (e) {\n    LOG.error(e);\n}\n\nif (current === null) {\n    var mqo = {\n        query: function(m) {\n			time.forEach(function(t) {\n   		    var iao = {\n    		        execute: function(menu,item) {\n					    var dt = TS.getFinalMessage(RRT.setTransportPause(TS.from, t));\n					    TS.sendDisplay(dt);\n    		        }\n    		    }\n    			var ia = new JavaAdapter(pkg.ItemAction, iao);\n				var item = new ActionItem(\"Pausa: \" + t + \"min\", t, ia);\n				menu.addItem(item);\n			});\n        }\n    }\n    var mq = new JavaAdapter(pkg.MenuQuery, mqo);\n	var menu = new Menu(TS, null, mq);\n	menu.doQuery();\n	TS.sendMenu(menu);\n} else {\n	var dto = {\n	    key: function(key) {\n        		if (key.equals(\"ok\")) { // java.lang.String\n        			var dt = TS.getFinalMessage(RRT.setTransportPause(TS.from, 0));\n        			TS.sendDisplay(dt);\n        		} else {\n        			TS.sendRelease();\n        		}\n        }\n	}\n    var dt = new JavaAdapter(pkg.DisplayText, dto);\n    dt.text = \'Ramal em pausa até \' + current + \'. Pressione OK para finalizar a pausa\';\n	TS.sendDisplay(dt);\n}\n\nfunction parseTime(time) {\n    var s = time.split(\'\\:\');\n    return { h: parseInt(s[0]), m: parseInt(s[1]) };\n}'
WHERE id_text_application = 5;
UPDATE text_applications SET text_application = 'Cancelar aceite', 
code = 'var pkg = com.sh.multitone.server.spectralink.textservice;\nimportPackage(pkg);\ndefineClass(Menu);\ndefineClass(MenuQuery);\ndefineClass(ItemAction);\ndefineClass(ActionItem);\ndefineClass(DisplayText);\nvar util = com.sh.multitone.server.util;\nimportPackage(util);\n\nvar events = RRT.getCancelableEvents(TS.from);		\nLOG.debug(\"{}:{} cancelable events\", TS.from, events.size());\nif (events.size() === 0) {\n	var dt = TS.getFinalMessage(\"Não foi encontrado nenhum evento que possa ter seu aceite cancelado para este ramal\");\n	TS.sendDisplay(dt);\n} else {\n    var mqo = {\n        query: function(menu) {\n            for (var i = 0; i < events.size(); i++) {\n                var e = events.get(i);\n    			var text;\n    			if (e.getUser() instanceof com.sh.multitone.server.daemons.EventsDaemon.EventItem) {\n    				var ei = e.getUser();\n    				text = ei.getEventType().getEventType();\n    			} else if (e.getUser() instanceof com.sh.multitone.server.daemons.TransportsDaemon.Transport) {\n    				var t = e.getUser();\n    				text = t.getTransportRequest().getPatientName();\n    				if (text.length() < 3) { // java.lang.String\n    				    LOG.debug(\"before: {}\", typeof text);\n    				    text = \"Nome: \" + text;\n    				    LOG.debug(\"after: {}\", typeof text);\n    				}\n    			} else {\n    				continue;\n    			}\n    			var iao = {\n    			    execute: function(menu, item) {\n    					var dt;							\n    					if (item.data instanceof com.sh.multitone.server.daemons.EventsDaemon.EventItem) {\n    						var ei = e.getUser();\n    						var eventType = ei.getEventType();\n    						var bed = ei.getBed();\n    						var text = \"Cancelar aceite de: \" + eventType.getEventType() + \" \" + \n    										\"Localidade: \" + Tools.getDefaultLocation(bed) + \" às \" + \n    										new Date(parseInt(ei.getT0())).toLocaleTimeString();\n    						dt = new DisplayText(menu, text);\n    					} else if (item.data instanceof com.sh.multitone.server.daemons.TransportsDaemon.Transport) {\n    						var t = e.getUser();\n    						var bed = t.getBed1();\n    						var text = \"Nº\" + t.getTransportRequest().getPatientId() + \" \" +\n    								t.getTransportRequest().getPatientName() + \" Para: \" +    \n    										Tools.getDefaultLocation(bed) + \" (\" + \n    										new Date(parseInt(t.getT0())).toLocaleTimeString() + \")\";\n    						dt = new DisplayText(menu, text);\n    					} else {\n    						return;\n    					}\n    					\n    					var iao0 = {\n    					    execute: function(menu, item) {\n    							var dt = TS.getFinalMessage(RRT.cancelAccept(e, TS.getFrom()));\n    							TS.sendDisplay(dt);\n    					    }\n    					}\n    					var ia0 = new JavaAdapter(pkg.ItemAction, iao0);\n    					dt.setAction(\"ok\", ia0);\n    					\n    					var iao1 = {\n    					    execute: function(menu, item) {\n    					        TS.sendMenu(menu);\n    					    }\n    					}\n    					var ia1 = new JavaAdapter(pkg.ItemAction, iao1);\n    					dt.setAction(\"left\",  ia1);\n    					TS.sendDisplay(dt);\n    			    }\n    			}\n    			var ia = new JavaAdapter(pkg.ItemAction, iao);\n    			var item = new ActionItem(text, e.getUser(), ia);\n    			menu.addItem(item);\n    		}\n        }\n    }\n    var mq = new JavaAdapter(pkg.MenuQuery, mqo);\n    var menu = new Menu(TS, null, mq);\n    menu.doQuery();\n    TS.sendMenu(menu);			\n}\n\n'
WHERE id_text_application = 6;
UPDATE text_applications SET text_application = 'Observações da tarefa', 
code = 'var pkgts = com.sh.multitone.server.spectralink.textservice;\nimportPackage(pkgts);\ndefineClass(Menu);\ndefineClass(MenuQuery);\ndefineClass(ItemAction);\ndefineClass(ActionItem);\ndefineClass(DisplayText);\ndefineClass(Prompt);\nvar pkgutil = com.sh.multitone.server.util;\nimportPackage(pkgutil);\n\nvar remarks = null;\ntry {\n    if (ARGS != null) {\n        if (ARGS.hasOwnProperty(\"remarks\") && Array.isArray(ARGS.remarks)) {\n            remarks = ARGS.remarks;\n        }\n    }\n} catch (e) {\n    LOG.debug(e);\n}\n\nvar e = RRT.getCurrentEvent(TS.from);\nif (e === null) {\n	var dt = TS.getFinalMessage(\"Não há evento associado a esse ramal\");\n	TS.sendDisplay(dt);\n} else {\n    if (e.getUser() instanceof com.sh.multitone.server.daemons.EventsDaemon.EventItem) {\n		var ei = e.getUser();\n		var promptText = ei.getEventType().getEventType() + \" \" + Tools.getDefaultLocation(ei.getBed());\n		var eventId = ei.getIdEvent();\n		runApp(promptText, eventId, false);		\n	} else if (e.getUser() instanceof com.sh.multitone.server.daemons.TransportsDaemon.Transport) {\n		var t = e.getUser();\n		var transportId = t.getIdEvent();\n		var promptText = \"Nº\" + t.getTransportRequest().getPatientId() + \" \" +\n    							t.getTransportRequest().getPatientName() + \" \" +\n    							\"Para: \" +  Tools.getDefaultLocation(t.getBed1());\n		runApp(promptText, transportId, true);\n	} else {\n    	var dt = TS.getFinalMessage(\"Tipo de tarefa desconhecido\");\n    	TS.sendDisplay(dt);\n	}\n}\n\nfunction runApp(promptText, id, transport) {\n	if (remarks == null) {\n		sendPrompt(promptText, id, transport);\n	} else {\n		var mqo = {\n			query: function(menu) {\n				remarks.forEach(function(remark) {\n					var iao = {\n						execute: function(menu, item) {\n							if (item.text == \"[Outro]\") {\n								sendPrompt(promptText, id, transport);\n							} else {\n								writeRemarks(id, item.text, transport);\n							}\n						}\n					}\n					var ia = new JavaAdapter(pkgts.ItemAction, iao);\n					var item = new ActionItem(remark, null, ia);\n					menu.addItem(item);\n				});\n			}\n		}\n		var mq = new JavaAdapter(pkgts.MenuQuery, mqo);\n		var menu = new Menu(TS, null, mq);\n		menu.doQuery();\n		TS.sendMenu(menu);\n	}\n}\n\nfunction sendPrompt(promptText, id, transport) {\n    var po = {\n        text: function(text) {\n    		writeRemarks(id, text, transport);\n        }\n    }\n    var prompt = new JavaAdapter(pkgts.Prompt, po);\n    prompt.prompt = \"Observações para [\" + promptText + \"]\";\n    prompt.mode = \"alfa\";\n    LOG.debug(\"prompt: {}\", prompt.prompt);\n    TS.sendPrompt(prompt);\n}\n\nfunction writeRemarks(id, text, transport) {\n	LOG.info(\"[{}] REMARKS: [{}:{}:{}]\", TS.from, text, id, transport);\n    var msg = updateRemarks(id, text, transport) ? \"Observações atualizadas com sucesso\" : \"Erro ao atualizar as observações\";\n    var dt = TS.getFinalMessage(msg);\n    TS.sendDisplay(dt);\n}\n\nfunction updateRemarks(id, text, transport) {\n	var con = null;\n	var ps = null;\n	try {\n		con = Tools.getCon();\n		if (transport) {\n			ps = con.prepareStatement(\"UPDATE transports SET remarks=? WHERE id_transport=?\");\n		} else {\n			ps = con.prepareStatement(\"UPDATE events SET remarks=? WHERE id_event=?\");\n		}\n		ps.setString(1, text);\n		ps.setInt(2, id);\n		LOG.debug(Tools.stripObject(ps));\n		ps.executeUpdate();\n		return true;\n	} catch (e) {\n		LOG.error(e);\n		return false;\n	} finally {\n		DbUtils.closeQuietly(con, ps, null);\n	}\n}\n\n'
WHERE id_text_application = 7;
INSERT INTO text_applications (id_text_application, text_application, code)
VALUES (
8, 'Cancelar transporte', 'var pkgts = com.sh.multitone.server.spectralink.textservice;\nimportPackage(pkgts);\ndefineClass(Menu);\ndefineClass(MenuQuery);\ndefineClass(ItemAction);\ndefineClass(ActionItem);\ndefineClass(DisplayText);\ndefineClass(Prompt);\nvar pkgutil = com.sh.multitone.server.util;\nimportPackage(pkgutil);\n\n\nvar remarks = null;\ntry {\n    if (ARGS != null) {\n        if (ARGS.hasOwnProperty(\"remarks\") && Array.isArray(ARGS.remarks)) {\n            remarks = ARGS.remarks;\n        }\n    }\n} catch (e) {\n    LOG.debug(e);\n}\n\nvar e = RRT.getCurrentEvent(TS.from);\nif (e === null) {\n	var dt = TS.getFinalMessage(\"Não há evento associado a esse ramal\");\n	TS.sendDisplay(dt);\n} else {\n    if (e.getUser() instanceof com.sh.multitone.server.daemons.EventsDaemon.EventItem) {\n		var ei = e.getUser();\n		var promptText = ei.getEventType().getEventType() + \" \" + Tools.getDefaultLocation(ei.getBed());\n		var eventId = ei.getIdEvent();\n		runApp(promptText, eventId, false);		\n	} else if (e.getUser() instanceof com.sh.multitone.server.daemons.TransportsDaemon.Transport) {\n		var t = e.getUser();\n		var transportId = t.getIdEvent();\n		var promptText = \"Nº\" + t.getTransportRequest().getPatientId() + \" \" +\n    							t.getTransportRequest().getPatientName() + \" \" +\n    							\"Para: \" +  Tools.getDefaultLocation(t.getBed1());\n		runApp(promptText, transportId, true);\n	} else {\n    	var dt = TS.getFinalMessage(\"Tipo de tarefa desconhecido\");\n    	TS.sendDisplay(dt);\n	}\n}\n\nfunction runApp(promptText, id, transport) {\n	if (remarks == null) {\n		sendPrompt(promptText, id, transport);\n	} else {\n		var mqo = {\n			query: function(menu) {\n				remarks.forEach(function(remark) {\n					var iao = {\n						execute: function(menu, item) {\n							if (item.text == \"[Outro]\") {\n								sendPrompt(promptText, id, transport);\n							} else {\n								writeRemarks(id, item.text, transport);\n							}\n						}\n					}\n					var ia = new JavaAdapter(pkgts.ItemAction, iao);\n					var item = new ActionItem(remark, null, ia);\n					menu.addItem(item);\n				});\n			}\n		}\n		var mq = new JavaAdapter(pkgts.MenuQuery, mqo);\n		var menu = new Menu(TS, null, mq);\n		menu.doQuery();\n		TS.sendMenu(menu);\n	}\n}\n\nfunction sendPrompt(promptText, id, transport) {\n    var po = {\n        text: function(text) {\n    		writeRemarks(id, text, transport);\n        }\n    }\n    var prompt = new JavaAdapter(pkgts.Prompt, po);\n    prompt.prompt = \"Observações para [\" + promptText + \"]\";\n    prompt.mode = \"alfa\";\n    LOG.debug(\"prompt: {}\", prompt.prompt);\n    TS.sendPrompt(prompt);\n}\n\nfunction writeRemarks(id, text, transport) {\n	LOG.info(\"[{}] REMARKS: [{}:{}:{}]\", TS.from, text, id, transport);\n	var msg;\n	if (transport == false) {\n	     msg = \"Cancelamento de evento via MSF não implementado no momento\";\n	} else {\n	    var result = TRANSPORT.handsetCancelTransport(id, TS.from, text);\n	    msg = result ? \"Cancelamento de transoirte realizado com sucesso\" : \"Erro ao cancelar transporte\";\n	}\n    var dt = TS.getFinalMessage(msg);\n    TS.sendDisplay(dt);\n}\n\nfunction updateRemarks(id, text, transport) {\n	var con = null;\n	var ps = null;\n	try {\n		con = Tools.getCon();\n		if (transport) {\n			ps = con.prepareStatement(\"UPDATE transports SET remarks=? WHERE id_transport=?\");\n		} else {\n			ps = con.prepareStatement(\"UPDATE events SET remarks=? WHERE id_event=?\");\n		}\n		ps.setString(1, text);\n		ps.setInt(2, id);\n		LOG.debug(Tools.stripObject(ps));\n		ps.executeUpdate();\n		return true;\n	} catch (e) {\n		LOG.error(e);\n		return false;\n	} finally {\n		DbUtils.closeQuietly(con, ps, null);\n	}\n}\n\n'
);

alter table transports 
add column remarks varchar(255) null;

drop view view_transports;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_transports` AS select `a`.`id_transport` AS `id_transport`,`a`.`id_patient` AS `id_patient`,`a`.`patient_name` AS `patient_name`,`a`.`requester_name` AS `requester_name`,`b`.`transport_type` AS `transport_type`,`c`.`transport_reason` AS `transport_reason`,`a`.`id_transport_type` AS `id_transport_type`,`a`.`id_transport_reason` AS `id_transport_reason`,`a`.`t0` AS `t0`,`a`.`priority` AS `priority`,`a`.`biohazard` AS `biohazard`,`es0`.`event_source` AS `t0_event_source`,`a`.`t0_event_source` AS `id_t0_event_source`,`a`.`t0_event_data` AS `t0_event_data`,`a`.`t1` AS `t1`,`es1`.`event_source` AS `t1_event_source`,`a`.`t1_event_source` AS `id_t1_event_source`,`a`.`t1_event_data` AS `t1_event_data`,`a`.`t2` AS `t2`,`es2`.`event_source` AS `t2_event_source`,`a`.`t2_event_source` AS `id_t2_event_source`,`a`.`t2_event_data` AS `t2_event_data`,`a`.`t3` AS `t3`,`es3`.`event_source` AS `t3_event_source`,`a`.`t3_event_source` AS `id_t3_event_source`,`a`.`t3_event_data` AS `t3_event_data`,`a`.`t4` AS `t4`,`es4`.`event_source` AS `t4_event_source`,`a`.`t4_event_source` AS `id_t4_event_source`,`a`.`t4_event_data` AS `t4_event_data`,`a`.`cancel_reason` AS `cancel_reason`,`d`.`id_building` AS `id_building0`,`d`.`building` AS `building0`,`d`.`id_wing` AS `id_wing0`,`d`.`wing` AS `wing0`,`d`.`room` AS `room0`,`d`.`bed` AS `bed0`,`d`.`id_sector` AS `id_sector0`,`d`.`sector` AS `sector0`,`e`.`id_building` AS `id_building1`,`e`.`building` AS `building1`,`e`.`id_wing` AS `id_wing1`,`e`.`wing` AS `wing1`,`e`.`room` AS `room1`,`e`.`bed` AS `bed1`,`e`.`id_sector` AS `id_sector1`,`e`.`sector` AS `sector1`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`a`.`t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t1_date`,date_format(from_unixtime((`a`.`t2` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t2_date`,date_format(from_unixtime((`a`.`t3` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t3_date`,date_format(from_unixtime((`a`.`t4` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t4_date`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y') AS `t0_day`,date_format(from_unixtime((`a`.`t0` / 1000)),'%H:%i:%s') AS `t0_time`,if((date_format(from_unixtime((`a`.`t0` / 1000)),'%H:%i:%s') between '07:00:00' and '18:59:59'),0,1) AS `shift`,`a`.`allocation_time` AS `allocation_time`,`a`.`accept_time` AS `accept_time`,`a`.`response_time` AS `response_time`,`a`.`activity_time` AS `activity_time`,`a`.`total_time` AS `total_time`,concat('',sec_to_time(`a`.`allocation_time`)) AS `allocation`,concat('',sec_to_time(`a`.`accept_time`)) AS `accept`,concat('',sec_to_time(`a`.`response_time`)) AS `response`,concat('',sec_to_time(`a`.`activity_time`)) AS `activity`,concat('',sec_to_time(`a`.`total_time`)) AS `total`,`a`.`handsets` AS `handsets`,`a`.`handset_attendances` AS `handset_attendances`,`a`.`remarks` AS `remarks` from (((((((((`transports` `a` join `transport_types` `b` on((`a`.`id_transport_type` = `b`.`id_transport_type`))) join `transport_reasons` `c` on((`a`.`id_transport_reason` = `c`.`id_transport_reason`))) join `view_beds` `d` on((`a`.`id_bed0` = `d`.`id_bed`))) join `view_beds` `e` on((`a`.`id_bed1` = `e`.`id_bed`))) join `event_sources` `es0` on((`a`.`t0_event_source` = `es0`.`id_event_source`))) left join `event_sources` `es1` on((`a`.`t1_event_source` = `es1`.`id_event_source`))) left join `event_sources` `es2` on((`a`.`t2_event_source` = `es2`.`id_event_source`))) left join `event_sources` `es3` on((`a`.`t3_event_source` = `es3`.`id_event_source`))) left join `event_sources` `es4` on((`a`.`t4_event_source` = `es4`.`id_event_source`)));

# -- transport cyclic group
ALTER TABLE `staff_members` 
ADD COLUMN `last_task` BIGINT NULL AFTER `transport`,
ADD INDEX `last_task` (`last_task` ASC);

ALTER TABLE `transport_types` 
ADD COLUMN `min_members` INT NOT NULL DEFAULT 1 AFTER `transport_type`;

# -- transport error counters
ALTER TABLE msf_log
ADD COLUMN reject INT NOT NULL DEFAULT 0,
ADD COLUMN timeout INT NOT NULL DEFAULT 0,
ADD COLUMN out_of_range INT NOT NULL DEFAULT 0,
ADD INDEX `idx_reject` (`reject` ASC),
ADD INDEX `idx_timeout` (`timeout` ASC),
ADD INDEX `idx_out_of_range` (`out_of_range` ASC);

DROP VIEW view_msf_log2;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_msf_log2` AS select `a`.`id_msf_log` AS `id_msf_log`,`a`.`id_transport` AS `id_transport`,`b`.`id_patient` AS `id_patient`,`b`.`patient_name` AS `patient_name`,`b`.`requester_name` AS `requester_name`,`a`.`id_msf` AS `id_msf`,`a`.`id_handset` AS `id_handset`,`a`.`id_msf_state` AS `id_msf_state`,`a`.`reject` AS `reject`,`a`.`timeout` AS `timeout`,`a`.`out_of_range` AS `out_of_range`,`a`.`s0_t0` AS `s0_t0`,`a`.`s0_t1` AS `s0_t1`,`a`.`s1_t0` AS `s1_t0`,`a`.`s1_t1` AS `s1_t1`,`a`.`s2_t0` AS `s2_t0`,`a`.`s2_t1` AS `s2_t1`,(((`a`.`s0_t1` - `b`.`t0`) / 1000) DIV 1) AS `s0_elapsed`,(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000) DIV 1) AS `s1_elapsed`,(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000) DIV 1) AS `s2_elapsed`,sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) AS `s0_elapsed_fmt`,sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) AS `s1_elapsed_fmt`,sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) AS `s2_elapsed_fmt`,date_format(from_unixtime((`a`.`s0_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s0_date`,date_format(from_unixtime((`a`.`s1_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s1_date`,date_format(from_unixtime((`a`.`s2_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s2_date`,`b`.`t0` AS `t0`,date_format(from_unixtime((`b`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`b`.`t0` / 1000)),'%H:%i:%s') AS `t0_time`,if((date_format(from_unixtime((`b`.`t0` / 1000)),'%H:%i:%s') between '07:00:00' and '18:59:59'),0,1) AS `shift`,`b`.`id_transport_type` AS `id_transport_type`,`c`.`transport_type` AS `transport_type`,`b`.`id_transport_reason` AS `id_transport_reason`,`d`.`transport_reason` AS `transport_reason`,`e`.`id_building` AS `id_building0`,`e`.`building` AS `building0`,`e`.`id_wing` AS `id_wing0`,`e`.`wing` AS `wing0`,`e`.`room` AS `room0`,`e`.`bed` AS `bed0`,`e`.`sector` AS `sector0`,`e`.`id_sector` AS `id_sector0`,`f`.`id_building` AS `id_building1`,`f`.`building` AS `building1`,`f`.`id_wing` AS `id_wing1`,`f`.`wing` AS `wing1`,`f`.`room` AS `room1`,`f`.`bed` AS `bed1`,`f`.`sector` AS `sector1`,`f`.`id_sector` AS `id_sector1`,`g`.`msf_state` AS `msf_state`,`h`.`handset` AS `handset`,`h`.`address` AS `address`,concat(`h`.`address`,' (',ifnull(`i`.`staff_member`,`h`.`handset`),')') AS `handset_result`,concat(ifnull(`i`.`staff_member`,`h`.`handset`),' [',`g`.`msf_state`,' ',convert((case when (`a`.`id_msf_state` = 1) then sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) when (`a`.`id_msf_state` = 2) then sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) when (`a`.`id_msf_state` = 3) then sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) else '' end) using latin1),']') AS `result`,`i`.`id_staff_member` AS `id_staff_member`,`i`.`registration` AS `registration`,`i`.`staff_member` AS `staff_member`,`i`.`transport` AS `transport`,if(((`b`.`t4_event_source` = 7) or ((`b`.`t4_event_source` = 5) and isnull(`b`.`cancel_reason`))),TRUE,FALSE) AS `transport_finished` from ((((((((`msf_log` `a` join `transports` `b` on((`a`.`id_transport` = `b`.`id_transport`))) join `transport_types` `c` on((`b`.`id_transport_type` = `c`.`id_transport_type`))) join `transport_reasons` `d` on((`b`.`id_transport_reason` = `d`.`id_transport_reason`))) join `view_beds` `e` on((`b`.`id_bed0` = `e`.`id_bed`))) join `view_beds` `f` on((`b`.`id_bed1` = `f`.`id_bed`))) join `msf_states` `g` on((`a`.`id_msf_state` = `g`.`id_msf_state`))) join `handsets` `h` on((`a`.`id_handset` = `h`.`id_handset`))) left join `staff_members` `i` on((`a`.`id_staff_member` = `i`.`id_staff_member`)));

# -- transport priority / transport_reason
ALTER TABLE `transport_reasons` 
ADD COLUMN `priority` INT NOT NULL DEFAULT 1;

# -- transport max_time based on origin
ALTER TABLE beds
ADD COLUMN transport_max_time INT NOT NULL DEFAULT 0;

DROP VIEW view_beds;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_beds` AS select `c`.`id_building` AS `id_building`,`c`.`building` AS `building`,`c`.`id_wing` AS `id_wing`,`c`.`wing` AS `wing`,`a`.`id_room` AS `id_room`,`b`.`room` AS `room`,`b`.`beds` AS `beds`,`a`.`id_bed` AS `id_bed`,`a`.`bed` AS `bed`,`a`.`id_sector` AS `id_sector`,`d`.`sector` AS `sector`,`c`.`r4` AS `r4_wing`,`c`.`r5_ext` AS `r5_ext_wing`,`b`.`r4` AS `r4_room`,`b`.`r5_ext` AS `r5_ext_room`,`a`.`r4` AS `r4`,`a`.`r5_ext` AS `r5_ext`,`a`.`id_mv_bed` AS `id_mv_bed`,`a`.`extension` AS `extension`,`a`.`hl7` AS `hl7`,`a`.`smart_hospitality` AS `smart_hospitality`,`a`.`id_reader` AS `id_reader`,`a`.`transport_max_time` AS `transport_max_time`,`e`.`patient_name` AS `patient_name`,date_format(`e`.`birth_date`,'%d/%m/%Y') AS `birth_date`,`e`.`id_service` AS `id_service`,`e`.`id_mv` AS `id_mv`,`e`.`operations` AS `operations`,`e`.`state` AS `state`,`e`.`c_state` AS `c_state`,`e`.`last_id_mv` AS `last_id_mv`,`e`.`last_operations` AS `last_operations`,`e`.`last_state` AS `last_state`,`e`.`last_c_state` AS `last_c_state`,(select group_concat(concat(`e`.`event_type`,':',`r`.`tap_rule`) order by `e`.`event_type` ASC separator ',') from ((`bed_tap_actions` `x` left join `event_types` `e` on((`e`.`id_event_type` = `x`.`id_event_type`))) left join `tap_rules` `r` on((`r`.`id_tap_rule` = `x`.`id_tap_rule`))) where (`x`.`id_bed` = `a`.`id_bed`) group by `x`.`id_bed`) AS `tap_actions`,(select group_concat(concat(`e`.`event_type`,':',`m`.`msf_rrt_setup`) order by `e`.`event_type` ASC separator ',') from ((`bed_msf_actions` `x` left join `event_types` `e` on((`e`.`id_event_type` = `x`.`id_event_type`))) left join `msf_rrt_setup` `m` on((`m`.`id_msf_rrt_setup` = `x`.`id_msf_rrt_setup`))) where (`x`.`id_bed` = `a`.`id_bed`) group by `x`.`id_bed`) AS `msf_actions` from ((((`beds` `a` join `view_rooms` `b` on((`a`.`id_room` = `b`.`id_room`))) join `view_wings` `c` on((`b`.`id_wing` = `c`.`id_wing`))) left join `sectors` `d` on((`a`.`id_sector` = `d`.`id_sector`))) left join `services` `e` on((`a`.`id_service` = `e`.`id_service`)));

# -- handset audit improvement
ALTER TABLE `handset_log` 
ADD COLUMN `id_event` INT NULL AFTER `rssi4`,
ADD COLUMN `id_transport` INT NULL AFTER `id_event`,
ADD COLUMN `id_staff_member` INT NULL AFTER `id_transport`,
ADD INDEX `fk_handset_log_4_idx` (`id_event` ASC),
ADD INDEX `fk_handset_log_5_idx` (`id_transport` ASC),
ADD INDEX `fk_handset_log_6_idx` (`id_staff_member` ASC);
ALTER TABLE `handset_log` 
ADD CONSTRAINT `fk_handset_log_4`
  FOREIGN KEY (`id_event`)
  REFERENCES `events` (`id_event`)
  ON DELETE SET NULL
  ON UPDATE CASCADE,
ADD CONSTRAINT `fk_handset_log_5`
  FOREIGN KEY (`id_transport`)
  REFERENCES `transports` (`id_transport`)
  ON DELETE SET NULL
  ON UPDATE CASCADE,
ADD CONSTRAINT `fk_handset_log_6`
  FOREIGN KEY (`id_staff_member`)
  REFERENCES `staff_members` (`id_staff_member`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;
  
INSERT INTO `handset_log_srcs` (`id_handset_log_src`, `handset_log_src`) VALUES ('5', 'LOGIN');
INSERT INTO `handset_log_srcs` (`id_handset_log_src`, `handset_log_src`) VALUES ('6', 'LOGOUT');

DROP VIEW view_handset_log;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_handset_log` AS select `a`.`id_handset_log` AS `id_handset_log`,`a`.`id_handset` AS `id_handset`,`a`.`id_handset_log_src` AS `id_handset_log_src`,`d`.`endpoint_release` AS `release_reason`,`a`.`battery` AS `battery`,`a`.`check_time` AS `check_time`,`a`.`charging` AS `charging`,`a`.`rpn0` AS `rpn0`,`a`.`rssi0` AS `rssi0`,`a`.`rpn1` AS `rpn1`,`a`.`rssi1` AS `rssi1`,`a`.`rpn2` AS `rpn2`,`a`.`rssi2` AS `rssi2`,`a`.`rpn3` AS `rpn3`,`a`.`rssi3` AS `rssi3`,`a`.`rpn4` AS `rpn4`,`a`.`rssi4` AS `rssi4`,((`a`.`battery` * 100) / 7) AS `battery_perc`,((`a`.`rssi0` * 100) / 128) AS `rssi0_perc`,((`a`.`rssi1` * 100) / 128) AS `rssi1_perc`,((`a`.`rssi2` * 100) / 128) AS `rssi2_perc`,((`a`.`rssi3` * 100) / 128) AS `rssi3_perc`,((`a`.`rssi4` * 100) / 128) AS `rssi4_perc`,date_format(from_unixtime(((`a`.`check_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `check_date`,`b`.`address` AS `address`,`b`.`handset` AS `handset`,`c`.`handset_log_src` AS `handset_log_src`,`a`.`id_staff_member` AS `id_staff_member`,`e`.`staff_member` AS `staff_member`,`e`.`transport` AS `transport` from ((((`handset_log` `a` left join `handsets` `b` on((`a`.`id_handset` = `b`.`id_handset`))) left join `handset_log_srcs` `c` on((`a`.`id_handset_log_src` = `c`.`id_handset_log_src`))) left join `endpoint_releases` `d` on((`a`.`release_reason` = `d`.`id_endpoint_release`))) left join `staff_members` `e` on((`a`.`id_staff_member` = `e`.`id_staff_member`)));

# -- staff_members udpate (allow null on staff_member to reuse cards - BADIM)
ALTER TABLE `staff_members` 
CHANGE COLUMN `staff_member` `staff_member` varchar(150) NULL;

# -- view_tap_rules tap_cancel_pagers join fix
DROP VIEW view_tap_rules;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_tap_rules` AS select `a`.`id_tap_rule` AS `id_tap_rule`,`a`.`tap_rule` AS `tap_rule`,`a`.`format` AS `format`,`a`.`format_cancel` AS `format_cancel`,group_concat(concat('[',`b`.`offset`,'s: ',`b`.`pagers`,']') order by `b`.`id_tap_step` ASC separator ',') AS `steps`,`c`.`cancel_pagers` AS `cancel_pagers` from ((`tap_rules` `a` join `view_tap_steps` `b` on((`a`.`id_tap_rule` = `b`.`id_tap_rule`))) left join `view_tap_cancel_pagers` `c` on((`a`.`id_tap_rule` = `c`.`id_tap_rule`))) group by `a`.`id_tap_rule`;

# -- spectralink pause registration
INSERT INTO `handset_log_srcs` (`id_handset_log_src`, `handset_log_src`) VALUES ('7', 'PAUSE_START');
INSERT INTO `handset_log_srcs` (`id_handset_log_src`, `handset_log_src`) VALUES ('8', 'PAUSE_FINISH');

# -- spectralink focused on agents (H9J FORK)
CREATE TABLE `staff_group_types` (
  `id_staff_group_type` int(11) NOT NULL,
  `staff_group_type` varchar(45) NOT NULL,
  PRIMARY KEY (`id_staff_group_type`),
  UNIQUE KEY `staff_group_type_UNIQUE` (`staff_group_type`)
) ENGINE=InnoDB DEFAULT CHARSET=latin1;

CREATE TABLE `staff_groups` (
  `id_staff_group` int(11) NOT NULL AUTO_INCREMENT,
  `staff_group` varchar(128) NOT NULL,
  `id_staff_group_type` int(11) NOT NULL,
  PRIMARY KEY (`id_staff_group`),
  UNIQUE KEY `staff_group_UNIQUE` (`staff_group`),
  KEY `fk_staff_groups_1_idx` (`id_staff_group_type`),
  CONSTRAINT `fk_staff_groups_1` FOREIGN KEY (`id_staff_group_type`) REFERENCES `staff_group_types` (`id_staff_group_type`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;

CREATE TABLE `staff_member_groups` (
  `id_staff_member_group` int(11) NOT NULL AUTO_INCREMENT,
  `id_staff_member` int(11) NOT NULL,
  `id_staff_group` int(11) NOT NULL,
  PRIMARY KEY (`id_staff_member_group`),
  UNIQUE KEY `UNIQUE` (`id_staff_member`,`id_staff_group`),
  KEY `fk_staff_member_groups_1_idx` (`id_staff_member`),
  KEY `fk_staff_member_groups_2_idx` (`id_staff_group`),
  CONSTRAINT `fk_staff_member_groups_1` FOREIGN KEY (`id_staff_member`) REFERENCES `staff_members` (`id_staff_member`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_staff_member_groups_2` FOREIGN KEY (`id_staff_group`) REFERENCES `staff_groups` (`id_staff_group`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;

# -- login_data for queue checking
ALTER TABLE `staff_members` 
ADD COLUMN `login_data` VARCHAR(255) NULL;

# -- remove OFFLINE (never used)
DELETE FROM msf_states WHERE id_msf_state=-3;

INSERT INTO staff_group_types (id_staff_group_type, staff_group_type) VALUES (0, 'Códigos'), (1, 'Transporte');

INSERT INTO staff_groups (id_staff_group, staff_group, id_staff_group_type) VALUES (1, 'Transporte', 1);
INSERT INTO staff_member_groups (id_staff_group, id_staff_member)
SELECT 1, id_staff_member FROM staff_members WHERE transport=TRUE;

ALTER TABLE `broadcast_groups` 
ADD COLUMN `id_staff_group_type` INT NULL AFTER `transport`,
ADD INDEX `fk_broadcast_groups_1_idx` (`id_staff_group_type` ASC);
ALTER TABLE `broadcast_groups` 
ADD CONSTRAINT `fk_broadcast_groups_1`
 FOREIGN KEY (`id_staff_group_type`)
 REFERENCES `staff_group_types` (`id_staff_group_type`)
 ON DELETE SET NULL
 ON UPDATE CASCADE;

UPDATE broadcast_groups SET id_staff_group_type = IF(transport, 1, 0);

# -- transport column has been superceeded by id_support_group_type=1 (new ENUM)
ALTER TABLE staff_members
DROP COLUMN transport;

ALTER TABLE broadcast_groups
DROP COLUMN transport;

# -- TODO: FIX VIEWS AND CODE!
DELIMITER $$
CREATE FUNCTION `CAST_TO_BIT`(N INT) RETURNS bit(1)
BEGIN
    RETURN N;
END$$
DELIMITER ;

DROP VIEW view_handsets;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_handsets` AS select `a`.`id_handset` AS `id_handset`,`a`.`address` AS `address`,`a`.`handset` AS `handset`,concat(`a`.`handset`,' (',`a`.`address`,')') AS `handset_desc`,`a`.`alarm_battery_level` AS `alarm_battery_level`,`a`.`alarm_signal_errors` AS `alarm_signal_errors`,`a`.`check_interval` AS `check_interval`,`a`.`id_msf_alarm_setup` AS `id_msf_alarm_setup`,`a`.`check_time` AS `check_time`,date_format(from_unixtime(((`a`.`check_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `check_date`,concat('',sec_to_time((unix_timestamp(now()) - ((`a`.`check_time` / 1000) DIV 1)))) AS `check_elapsed`,`a`.`battery` AS `battery`,`a`.`charging` AS `charging`,`a`.`rpn0` AS `rpn0`,`a`.`rssi0` AS `rssi0`,`a`.`rpn1` AS `rpn1`,`a`.`rssi1` AS `rssi1`,`a`.`rpn2` AS `rpn2`,`a`.`rssi2` AS `rssi2`,`a`.`rpn3` AS `rpn3`,`a`.`rssi3` AS `rssi3`,`a`.`rpn4` AS `rpn4`,`a`.`rssi4` AS `rssi4`,group_concat(`c`.`broadcast_group` order by `c`.`broadcast_group` ASC separator ',') AS `group_list`,group_concat(`c`.`id_broadcast_group` order by `c`.`broadcast_group` ASC separator ',') AS `group_ids`,group_concat(if((`c`.`id_staff_group_type` = 1),1,0) order by `c`.`broadcast_group` ASC separator ',') AS `group_transports`,(select group_concat(`x`.`id_staff_group` order by `y`.`staff_group` ASC separator ',') from (`staff_member_groups` `x` join `staff_groups` `y` on((`x`.`id_staff_group` = `y`.`id_staff_group`))) where (`x`.`id_staff_member` = `a`.`id_staff_member`) group by `a`.`id_staff_member`) AS `staff_group_ids`,(select group_concat(`y`.`staff_group` order by `y`.`staff_group` ASC separator ',') from (`staff_member_groups` `x` join `staff_groups` `y` on((`x`.`id_staff_group` = `y`.`id_staff_group`))) where (`x`.`id_staff_member` = `a`.`id_staff_member`) group by `a`.`id_staff_member`) AS `staff_group_list`,(select group_concat(`y`.`id_staff_group_type` order by `y`.`staff_group` ASC separator ',') from (`staff_member_groups` `x` join `staff_groups` `y` on((`x`.`id_staff_group` = `y`.`id_staff_group`))) where (`x`.`id_staff_member` = `a`.`id_staff_member`) group by `a`.`id_staff_member`) AS `staff_group_types`,`a`.`login_time` AS `login_time`,`a`.`pause_limit` AS `pause_limit`,concat('',sec_to_time((((`a`.`pause_limit` / 1000) DIV 1) - unix_timestamp(now())))) AS `pause_remaining`,if((sum(if((`c`.`id_staff_group_type` = 1),1,0)) > 0),TRUE,FALSE) AS `has_transport`,date_format(from_unixtime(((`a`.`login_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `login_date`,`d`.`id_staff_member` AS `id_staff_member`,`d`.`registration` AS `registration`,`d`.`staff_member` AS `staff_member` from (((`handsets` `a` left join `handset_groups` `b` on((`a`.`id_handset` = `b`.`id_handset`))) left join `broadcast_groups` `c` on((`b`.`id_broadcast_group` = `c`.`id_broadcast_group`))) left join `staff_members` `d` on((`a`.`id_staff_member` = `d`.`id_staff_member`))) group by `a`.`id_handset`;
DROP VIEW view_broadcast_groups;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_broadcast_groups` AS select `a`.`id_broadcast_group` AS `id_broadcast_group`,`a`.`broadcast_code` AS `broadcast_code`,`a`.`broadcast_group` AS `broadcast_group`,`a`.`id_staff_group_type` AS `id_staff_group_type`,`d`.`staff_group_type` AS `staff_group_type`,`CAST_TO_BIT`(if((`a`.`id_staff_group_type` = 1),1,0)) AS `transport`,group_concat(`c`.`handset_desc` order by `c`.`address` ASC separator ',') AS `handset_list`,count(`c`.`id_handset`) AS `handset_count` from (((`broadcast_groups` `a` left join `handset_groups` `b` on((`a`.`id_broadcast_group` = `b`.`id_broadcast_group`))) left join `view_handsets` `c` on((`b`.`id_handset` = `c`.`id_handset`))) left join `staff_group_types` `d` on((`a`.`id_staff_group_type` = `d`.`id_staff_group_type`))) group by `a`.`id_broadcast_group`;
DROP VIEW view_handset_log;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_handset_log` AS select `a`.`id_handset_log` AS `id_handset_log`,`a`.`id_handset` AS `id_handset`,`a`.`id_handset_log_src` AS `id_handset_log_src`,`d`.`endpoint_release` AS `release_reason`,`a`.`battery` AS `battery`,`a`.`check_time` AS `check_time`,`a`.`charging` AS `charging`,`a`.`rpn0` AS `rpn0`,`a`.`rssi0` AS `rssi0`,`a`.`rpn1` AS `rpn1`,`a`.`rssi1` AS `rssi1`,`a`.`rpn2` AS `rpn2`,`a`.`rssi2` AS `rssi2`,`a`.`rpn3` AS `rpn3`,`a`.`rssi3` AS `rssi3`,`a`.`rpn4` AS `rpn4`,`a`.`rssi4` AS `rssi4`,((`a`.`battery` * 100) / 7) AS `battery_perc`,((`a`.`rssi0` * 100) / 128) AS `rssi0_perc`,((`a`.`rssi1` * 100) / 128) AS `rssi1_perc`,((`a`.`rssi2` * 100) / 128) AS `rssi2_perc`,((`a`.`rssi3` * 100) / 128) AS `rssi3_perc`,((`a`.`rssi4` * 100) / 128) AS `rssi4_perc`,date_format(from_unixtime(((`a`.`check_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `check_date`,`b`.`address` AS `address`,`b`.`handset` AS `handset`,`c`.`handset_log_src` AS `handset_log_src`,`a`.`id_staff_member` AS `id_staff_member`,`e`.`staff_member` AS `staff_member` from ((((`handset_log` `a` left join `handsets` `b` on((`a`.`id_handset` = `b`.`id_handset`))) left join `handset_log_srcs` `c` on((`a`.`id_handset_log_src` = `c`.`id_handset_log_src`))) left join `endpoint_releases` `d` on((`a`.`release_reason` = `d`.`id_endpoint_release`))) left join `staff_members` `e` on((`a`.`id_staff_member` = `e`.`id_staff_member`)));
DROP VIEW view_msf_log2;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_msf_log2` AS select `a`.`id_msf_log` AS `id_msf_log`,`a`.`id_transport` AS `id_transport`,`b`.`id_patient` AS `id_patient`,`b`.`patient_name` AS `patient_name`,`b`.`requester_name` AS `requester_name`,`a`.`id_msf` AS `id_msf`,`a`.`id_handset` AS `id_handset`,`a`.`id_msf_state` AS `id_msf_state`,`a`.`reject` AS `reject`,`a`.`timeout` AS `timeout`,`a`.`out_of_range` AS `out_of_range`,`a`.`s0_t0` AS `s0_t0`,`a`.`s0_t1` AS `s0_t1`,`a`.`s1_t0` AS `s1_t0`,`a`.`s1_t1` AS `s1_t1`,`a`.`s2_t0` AS `s2_t0`,`a`.`s2_t1` AS `s2_t1`,(((`a`.`s0_t1` - `b`.`t0`) / 1000) DIV 1) AS `s0_elapsed`,(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000) DIV 1) AS `s1_elapsed`,(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000) DIV 1) AS `s2_elapsed`,sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) AS `s0_elapsed_fmt`,sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) AS `s1_elapsed_fmt`,sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) AS `s2_elapsed_fmt`,date_format(from_unixtime((`a`.`s0_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s0_date`,date_format(from_unixtime((`a`.`s1_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s1_date`,date_format(from_unixtime((`a`.`s2_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s2_date`,`b`.`t0` AS `t0`,date_format(from_unixtime((`b`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`b`.`t0` / 1000)),'%H:%i:%s') AS `t0_time`,if((date_format(from_unixtime((`b`.`t0` / 1000)),'%H:%i:%s') between '07:00:00' and '18:59:59'),0,1) AS `shift`,`b`.`id_transport_type` AS `id_transport_type`,`c`.`transport_type` AS `transport_type`,`b`.`id_transport_reason` AS `id_transport_reason`,`d`.`transport_reason` AS `transport_reason`,`e`.`id_building` AS `id_building0`,`e`.`building` AS `building0`,`e`.`id_wing` AS `id_wing0`,`e`.`wing` AS `wing0`,`e`.`room` AS `room0`,`e`.`bed` AS `bed0`,`e`.`sector` AS `sector0`,`e`.`id_sector` AS `id_sector0`,`f`.`id_building` AS `id_building1`,`f`.`building` AS `building1`,`f`.`id_wing` AS `id_wing1`,`f`.`wing` AS `wing1`,`f`.`room` AS `room1`,`f`.`bed` AS `bed1`,`f`.`sector` AS `sector1`,`f`.`id_sector` AS `id_sector1`,`g`.`msf_state` AS `msf_state`,`h`.`handset` AS `handset`,`h`.`address` AS `address`,concat(`h`.`address`,' (',ifnull(`i`.`staff_member`,`h`.`handset`),')') AS `handset_result`,concat(ifnull(`i`.`staff_member`,`h`.`handset`),' [',`g`.`msf_state`,' ',convert((case when (`a`.`id_msf_state` = 1) then sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) when (`a`.`id_msf_state` = 2) then sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) when (`a`.`id_msf_state` = 3) then sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) else '' end) using latin1),']') AS `result`,`i`.`id_staff_member` AS `id_staff_member`,`i`.`registration` AS `registration`,`i`.`staff_member` AS `staff_member`,if(((`b`.`t4_event_source` = 7) or ((`b`.`t4_event_source` = 5) and isnull(`b`.`cancel_reason`))),TRUE,FALSE) AS `transport_finished` from ((((((((`msf_log` `a` join `transports` `b` on((`a`.`id_transport` = `b`.`id_transport`))) join `transport_types` `c` on((`b`.`id_transport_type` = `c`.`id_transport_type`))) join `transport_reasons` `d` on((`b`.`id_transport_reason` = `d`.`id_transport_reason`))) join `view_beds` `e` on((`b`.`id_bed0` = `e`.`id_bed`))) join `view_beds` `f` on((`b`.`id_bed1` = `f`.`id_bed`))) join `msf_states` `g` on((`a`.`id_msf_state` = `g`.`id_msf_state`))) join `handsets` `h` on((`a`.`id_handset` = `h`.`id_handset`))) left join `staff_members` `i` on((`a`.`id_staff_member` = `i`.`id_staff_member`)));
DROP VIEW IF EXISTS view_staff_groups;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_staff_groups` AS select `a`.`id_staff_group` AS `id_staff_group`,`a`.`staff_group` AS `staff_group`,`a`.`id_staff_group_type` AS `id_staff_group_type`,group_concat(`c`.`staff_member` order by `c`.`staff_member` ASC separator ',') AS `members` from ((`staff_groups` `a` left join `staff_member_groups` `b` on((`a`.`id_staff_group` = `b`.`id_staff_group`))) left join `staff_members` `c` on((`b`.`id_staff_member` = `c`.`id_staff_member`))) group by `a`.`id_staff_group`;
DROP VIEW IF EXISTS view_staff_members;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_staff_members` AS select `a`.`id_staff_member` AS `id_staff_member`,`a`.`staff_member` AS `staff_member`,`a`.`registration` AS `registration`,`a`.`pager` AS `pager`,`a`.`card` AS `card`,`a`.`remarks` AS `remarks`,`a`.`last_task` AS `last_task`,`a`.`login_data` AS `login_data`,`CAST_TO_BIT`(if((count((`c`.`id_staff_group_type` = 1)) > 0),1,0)) AS `transport`,group_concat(`c`.`staff_group` order by `c`.`staff_group` ASC separator ',') AS `groups`,group_concat(`c`.`id_staff_group` order by `c`.`id_staff_group` ASC separator ',') AS `id_groups` from ((`staff_members` `a` left join `staff_member_groups` `b` on((`a`.`id_staff_member` = `b`.`id_staff_member`))) left join `staff_groups` `c` on((`b`.`id_staff_group` = `c`.`id_staff_group`))) group by `a`.`id_staff_member` order by `a`.`staff_member`;
DROP VIEW view_pagers;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_pagers` AS select `a`.`id_staff_member` AS `id_staff_member`,`a`.`staff_member` AS `staff_member`,`a`.`pager` AS `pager`,`a`.`transport` AS `transport`,`a`.`remarks` AS `remarks`,concat(`a`.`staff_member`,' (',`a`.`pager`,')') AS `pager_user` from `view_staff_members` `a` where (`a`.`pager` is not null);
DROP VIEW view_registrations;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_registrations` AS select `view_staff_members`.`id_staff_member` AS `id_staff_member`,`view_staff_members`.`staff_member` AS `staff_member`,`view_staff_members`.`registration` AS `registration`,`view_staff_members`.`remarks` AS `remarks`,`view_staff_members`.`transport` AS `transport` from `view_staff_members` where (`view_staff_members`.`registration` is not null);
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_handsets2` AS select `a`.`id_handset` AS `id_handset`,`a`.`address` AS `address`,`a`.`handset` AS `handset`,concat(`a`.`handset`,' (',`a`.`address`,')') AS `handset_desc`,`a`.`alarm_battery_level` AS `alarm_battery_level`,`a`.`alarm_signal_errors` AS `alarm_signal_errors`,`a`.`check_interval` AS `check_interval`,`a`.`id_msf_alarm_setup` AS `id_msf_alarm_setup`,`a`.`check_time` AS `check_time`,date_format(from_unixtime(((`a`.`check_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `check_date`,concat('',sec_to_time((unix_timestamp(now()) - ((`a`.`check_time` / 1000) DIV 1)))) AS `check_elapsed`,`a`.`battery` AS `battery`,`a`.`charging` AS `charging`,`a`.`rpn0` AS `rpn0`,`a`.`rssi0` AS `rssi0`,`a`.`rpn1` AS `rpn1`,`a`.`rssi1` AS `rssi1`,`a`.`rpn2` AS `rpn2`,`a`.`rssi2` AS `rssi2`,`a`.`rpn3` AS `rpn3`,`a`.`rssi3` AS `rssi3`,`a`.`rpn4` AS `rpn4`,`a`.`rssi4` AS `rssi4`,group_concat(`c`.`staff_group` order by `c`.`staff_group` ASC separator ',') AS `group_list`,group_concat(`c`.`id_staff_group` order by `c`.`staff_group` ASC separator ',') AS `group_ids`,group_concat(if((`c`.`id_staff_group_type` = 1),1,0) order by `c`.`staff_group` ASC separator ',') AS `group_transports`,`a`.`login_time` AS `login_time`,`a`.`pause_limit` AS `pause_limit`,concat('',sec_to_time((((`a`.`pause_limit` / 1000) DIV 1) - unix_timestamp(now())))) AS `pause_remaining`,if((sum(if((`c`.`id_staff_group_type` = 1),1,0)) > 0),TRUE,FALSE) AS `has_transport`,date_format(from_unixtime(((`a`.`login_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `login_date`,`d`.`id_staff_member` AS `id_staff_member`,`d`.`registration` AS `registration`,`d`.`staff_member` AS `staff_member` from (((`handsets` `a` join `staff_member_groups` `b` on((`a`.`id_staff_member` = `b`.`id_staff_member`))) left join `staff_groups` `c` on((`b`.`id_staff_group` = `c`.`id_staff_group`))) left join `staff_members` `d` on((`a`.`id_staff_member` = `d`.`id_staff_member`))) group by `a`.`id_handset`,`a`.`id_staff_member`;
DROP VIEW view_events;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_events` AS select `a`.`id_event` AS `id_event`,`d`.`event_category` AS `event_category`,`d`.`id_event_category` AS `id_event_category`,`a`.`id_event_type` AS `id_event_type`,`a`.`id_bed` AS `id_bed`,`a`.`t0` AS `t0`,`es0`.`event_source` AS `t0_event_source`,`a`.`t0_event_source` AS `id_t0_event_source`,`a`.`t0_event_data` AS `t0_event_data`,`a`.`t1` AS `t1`,`es1`.`event_source` AS `t1_event_source`,`a`.`t1_event_source` AS `id_t1_event_source`,`a`.`t1_event_data` AS `t1_event_data`,`a`.`t2` AS `t2`,`es2`.`event_source` AS `t2_event_source`,`a`.`t2_event_source` AS `id_t2_event_source`,`a`.`t2_event_data` AS `t2_event_data`,`a`.`cancel_reason` AS `cancel_reason`,`a`.`remarks` AS `remarks`,`b`.`event_type` AS `event_type`,`b`.`background` AS `background`,`c`.`id_building` AS `id_building`,`c`.`building` AS `building`,`c`.`id_wing` AS `id_wing`,`c`.`wing` AS `wing`,`c`.`id_room` AS `id_room`,`c`.`room` AS `room`,`c`.`bed` AS `bed`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y') AS `t0_day`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`a`.`t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t1_date`,date_format(from_unixtime((`a`.`t2` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t2_date`,`a`.`response_time` AS `response_time`,`a`.`activity_time` AS `activity_time`,`a`.`total_time` AS `total_time`,concat('',sec_to_time(`a`.`response_time`)) AS `response`,concat('',sec_to_time(`a`.`activity_time`)) AS `activity`,concat('',sec_to_time(`a`.`total_time`)) AS `total`,`a`.`handset_attendances` AS `handset_attendances`,`a`.`card_attendances` AS `card_attendances` from ((((((`events` `a` join `event_types` `b` on((`a`.`id_event_type` = `b`.`id_event_type`))) join `view_beds` `c` on((`a`.`id_bed` = `c`.`id_bed`))) join `event_categories` `d` on((`b`.`id_event_category` = `d`.`id_event_category`))) join `event_sources` `es0` on((`a`.`t0_event_source` = `es0`.`id_event_source`))) left join `event_sources` `es1` on((`a`.`t1_event_source` = `es1`.`id_event_source`))) left join `event_sources` `es2` on((`a`.`t2_event_source` = `es2`.`id_event_source`)));

# -- H9J CC FORK v

# -- new task setup using staff_groups
ALTER TABLE `msf_rrt_setup` 
ADD COLUMN `group_mode` INT NOT NULL DEFAULT 0, /* 0 = HANDSETS, 1 = AGENTS */
ADD COLUMN `call_mode` INT NOT NULL DEFAULT 0,  /* 0 = ALL, 1 = CYCLIC  (AGENTS ONLY)*/
ADD COLUMN `rauland_mode` INT NOT NULL DEFAULT 0,  /* 0 = CANCELABLE, 1 = IGNORE CANCEL, 2 = IGNORE CANCEL, ALLOW DUPLICATED EVENT */
ADD COLUMN `id_rrt_staff_group` INT NULL,
ADD COLUMN `id_rrt_supervisor_group` INT NULL,
ADD COLUMN `id_rrt_support_group` INT NULL,
ADD COLUMN `scripts` TEXT NULL;
ALTER TABLE `msf_rrt_setup` 
ADD INDEX `fk_msf_rrt_setup_4_idx` (`id_rrt_staff_group` ASC),
ADD INDEX `fk_msf_rrt_setup_5_idx` (`id_rrt_supervisor_group` ASC),
ADD INDEX `fk_msf_rrt_setup_6_idx` (`id_rrt_support_group` ASC);
ALTER TABLE `msf_rrt_setup` 
ADD CONSTRAINT `fk_msf_rrt_setup_4`
  FOREIGN KEY (`id_rrt_staff_group`)
  REFERENCES `staff_groups` (`id_staff_group`)
  ON DELETE SET NULL
  ON UPDATE CASCADE,
ADD CONSTRAINT `fk_msf_rrt_setup_5`
  FOREIGN KEY (`id_rrt_supervisor_group`)
  REFERENCES `staff_groups` (`id_staff_group`)
  ON DELETE SET NULL
  ON UPDATE CASCADE,
ADD CONSTRAINT `fk_msf_rrt_setup_6`
  FOREIGN KEY (`id_rrt_support_group`)
  REFERENCES `staff_groups` (`id_staff_group`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;
# -- BADIM does not have the following fk...
ALTER TABLE `msf_rrt_setup` 
DROP FOREIGN KEY `fk_msf_rrt_setup_1`;
ALTER TABLE `msf_rrt_setup` 
CHANGE COLUMN `id_broadcast_group` `id_broadcast_group` INT(11) NULL ;
ALTER TABLE `msf_rrt_setup` 
ADD CONSTRAINT `fk_msf_rrt_setup_1`
  FOREIGN KEY (`id_broadcast_group`)
  REFERENCES `broadcast_groups` (`id_broadcast_group`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;
  
# -- rrt_cancel has been superceeded by rauland_mode
UPDATE msf_rrt_setup SET rauland_mode = IFNULL(rrt_cancel,0);
ALTER TABLE msf_rrt_setup
DROP COLUMN rrt_cancel;

# -- new user setup: staff_groups filter
CREATE TABLE `user_staff_groups` (
  `id_user_staff_group` int(11) NOT NULL AUTO_INCREMENT,
  `id_user` int(11) NOT NULL,
  `id_staff_group` int(11) NOT NULL,
  PRIMARY KEY (`id_user_staff_group`),
  UNIQUE KEY `UNIQUE` (`id_user`,`id_staff_group`),
  KEY `fk_user_staff_groups_1_idx` (`id_user`),
  KEY `fk_user_staff_groups_2_idx` (`id_staff_group`),
  CONSTRAINT `fk_user_staff_groups_1` FOREIGN KEY (`id_user`) REFERENCES `users` (`id_user`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_user_staff_groups_2` FOREIGN KEY (`id_staff_group`) REFERENCES `staff_groups` (`id_staff_group`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;

DROP VIEW view_users;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_users` AS select `a`.`id_user` AS `id_user`,`a`.`id_user_rights` AS `id_user_rights`,`a`.`login` AS `login`,`a`.`md5_pwd` AS `md5_pwd`,`a`.`name` AS `name`,`a`.`preferences` AS `preferences`,`b`.`user_rights` AS `user_rights`,group_concat(distinct `d`.`event_category` order by `d`.`event_category` ASC separator ',') AS `event_categories`,group_concat(distinct `d`.`id_event_category` order by `d`.`id_event_category` ASC separator ',') AS `id_event_categories`,group_concat(distinct `f`.`alarm_type` order by `f`.`alarm_type` ASC separator ',') AS `alarm_types`,group_concat(distinct `f`.`id_alarm_type` order by `f`.`id_alarm_type` ASC separator ',') AS `id_alarm_types`,group_concat(distinct `h`.`id_bed` order by `h`.`id_bed` ASC separator ',') AS `id_beds`,group_concat(distinct `j`.`staff_group` order by `j`.`staff_group` ASC separator ',') AS `staff_groups`,group_concat(distinct `i`.`id_staff_group` order by `i`.`id_staff_group` ASC separator ',') AS `id_staff_groups` from (((((((((`users` `a` join `user_rights` `b` on((`a`.`id_user_rights` = `b`.`id_user_rights`))) left join `user_event_categories` `c` on((`a`.`id_user` = `c`.`id_user`))) left join `event_categories` `d` on((`c`.`id_event_category` = `d`.`id_event_category`))) left join `user_alarm_types` `e` on((`a`.`id_user` = `e`.`id_user`))) left join `alarm_types` `f` on((`e`.`id_alarm_type` = `f`.`id_alarm_type`))) left join `user_beds` `g` on((`a`.`id_user` = `g`.`id_user`))) left join `beds` `h` on((`g`.`id_bed` = `h`.`id_bed`))) left join `user_staff_groups` `i` on((`i`.`id_user` = `a`.`id_user`))) left join `staff_groups` `j` on((`i`.`id_staff_group` = `i`.`id_staff_group`))) group by `a`.`id_user`;

# -- multiple actions / event

# -- new table `tasks`
CREATE TABLE `tasks` (
  `id_task` INT NOT NULL AUTO_INCREMENT,
  `task` VARCHAR(45) NOT NULL,
  `remarks` VARCHAR(1024) NULL,
  `rauland_mode` INT NOT NULL,
  `allow_duplicates` BIT NOT NULL,
  `t1_mode` INT NOT NULL,
  `t2_mode` INT NOT NULL,
  `t3_mode` INT NOT NULL,
  `script_map` TEXT NULL,
  PRIMARY KEY (`id_task`),
  UNIQUE INDEX `task_UNIQUE` (`task` ASC));

# -- new table `action_types`
CREATE TABLE `action_types` (
  `id_action_type` INT NOT NULL,
  `action_type` VARCHAR(45) NULL,
  PRIMARY KEY (`id_action_type`),
  UNIQUE INDEX `action_type_UNIQUE` (`action_type` ASC));

INSERT INTO `action_types` (`id_action_type`, `action_type`) VALUES ('1', 'sl_task');
INSERT INTO `action_types` (`id_action_type`, `action_type`) VALUES ('2', 'sl_sms');
INSERT INTO `action_types` (`id_action_type`, `action_type`) VALUES ('3', 'sl_sms_adv');
INSERT INTO `action_types` (`id_action_type`, `action_type`) VALUES ('4', 'sl_text_call');
INSERT INTO `action_types` (`id_action_type`, `action_type`) VALUES ('5', 'fs_call');
INSERT INTO `action_types` (`id_action_type`, `action_type`) VALUES ('6', 'email');
INSERT INTO `action_types` (`id_action_type`, `action_type`) VALUES ('7', 'pager');

# -- new table `task_steps`
CREATE TABLE `task_steps` (
  `id_task_step` INT NOT NULL,
  `task_step` VARCHAR(45) NOT NULL,
  PRIMARY KEY (`id_task_step`),
  UNIQUE INDEX `task_step_UNIQUE` (`task_step` ASC));
  
INSERT INTO `task_steps` (`id_task_step`, `task_step`) VALUES ('1', 'Criação');
INSERT INTO `task_steps` (`id_task_step`, `task_step`) VALUES ('2', 'Aceite');
INSERT INTO `task_steps` (`id_task_step`, `task_step`) VALUES ('3', 'Início');
INSERT INTO `task_steps` (`id_task_step`, `task_step`) VALUES ('4', 'Término');

# -- new table `actions`
# -- actions / step / task
CREATE TABLE `actions` (
  `id_action` int(11) NOT NULL AUTO_INCREMENT,
  `id_task` int(11) NOT NULL,
  `id_task_step` int(11) NOT NULL,
  `id_action_type` int(11) NOT NULL,
  `action` varchar(128) NOT NULL,
  `code` text NOT NULL,
  PRIMARY KEY (`id_action`),
  UNIQUE KEY `action_UNIQUE` (`action`,`id_task`, `id_task_step`),
  KEY `fk_actions_1_idx` (`id_task`),
  KEY `fk_actions_2_ids` (`id_task_step`),
  KEY `fk_actions_3_idx` (`id_action_type`),
  CONSTRAINT `fk_actions_1` FOREIGN KEY (`id_task`) REFERENCES `tasks` (`id_task`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_actions_2` FOREIGN KEY (`id_task_step`) REFERENCES `task_steps` (`id_task_step`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_actions_3` FOREIGN KEY (`id_action_type`) REFERENCES `action_types` (`id_action_type`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;

# -- new table `bed_event_tasks`
# -- event @ location = task
CREATE TABLE `bed_event_tasks` (
  `id_bed_event_task` int(11) NOT NULL AUTO_INCREMENT,
  `id_bed` int(11) NOT NULL,
  `id_event_type` int(11) NOT NULL,
  `id_task` int(11) NOT NULL,
  PRIMARY KEY (`id_bed_event_task`),
  UNIQUE KEY `UNIQUE` (`id_bed`,`id_event_type`),
  KEY `fk_bed_event_tasks_1_idx` (`id_bed`),
  KEY `fk_bed_event_tasks_2_idx` (`id_event_type`),
  KEY `fk_bed_event_tasks_3_idx` (`id_task`),
  CONSTRAINT `fk_bed_event_tasks_1` FOREIGN KEY (`id_bed`) REFERENCES `beds` (`id_bed`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_bed_event_tasks_2` FOREIGN KEY (`id_event_type`) REFERENCES `event_types` (`id_event_type`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_bed_event_tasks_3` FOREIGN KEY (`id_task`) REFERENCES `tasks` (`id_task`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;

# -- added accept time:
# -- t0 = create time
# -- t1 = accept time
# -- t2 = start time
# -- t3 = finish time
ALTER TABLE `events` 
ADD COLUMN `t3` BIGINT NULL AFTER `t2_event_data`,
ADD COLUMN `t3_event_source` INT NULL AFTER `t3`,
ADD COLUMN `t3_event_data` VARCHAR(45) NULL AFTER `t3_event_source`,
ADD COLUMN `accept_time` INT NULL AFTER `t3_event_data`,
ADD INDEX `fk_events_t3_event_source_idx` (`t3_event_source` ASC),
ADD INDEX `INDEX_t3` (`t3` ASC),
ADD INDEX `INDEX_accept` (`accept_time` ASC);
ALTER TABLE `events` 
ADD CONSTRAINT `fk_events_t3_event_source`
  FOREIGN KEY (`t3_event_source`)
  REFERENCES `event_sources` (`id_event_source`)
  ON DELETE CASCADE
  ON UPDATE CASCADE;

# -- shift start/finish time index (new.t3=old.t2, new.t2=old.t1)
# -- new accept time will default to old start time
UPDATE events SET 
t3=t2, 
t3_event_source=t2_event_source,
t3_event_data=t2_event_data,
t2=t1, 
t2_event_source=t1_event_source,
t2_event_data=t1_event_data;

# -- update `view_events`
DROP VIEW view_events;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_events` AS select `a`.`id_event` AS `id_event`,`d`.`event_category` AS `event_category`,`d`.`id_event_category` AS `id_event_category`,`a`.`id_event_type` AS `id_event_type`,`a`.`id_bed` AS `id_bed`,`a`.`t0` AS `t0`,`es0`.`event_source` AS `t0_event_source`,`a`.`t0_event_source` AS `id_t0_event_source`,`a`.`t0_event_data` AS `t0_event_data`,`a`.`t1` AS `t1`,`es1`.`event_source` AS `t1_event_source`,`a`.`t1_event_source` AS `id_t1_event_source`,`a`.`t1_event_data` AS `t1_event_data`,`a`.`t2` AS `t2`,`es2`.`event_source` AS `t2_event_source`,`a`.`t2_event_source` AS `id_t2_event_source`,`a`.`t2_event_data` AS `t2_event_data`,`es3`.`event_source` AS `t3_event_source`,`a`.`t3` AS `t3`,`a`.`t3_event_source` AS `id_t3_event_source`,`a`.`t3_event_data` AS `t3_event_data`,`a`.`cancel_reason` AS `cancel_reason`,`a`.`remarks` AS `remarks`,`b`.`event_type` AS `event_type`,`b`.`background` AS `background`,`c`.`id_building` AS `id_building`,`c`.`building` AS `building`,`c`.`id_wing` AS `id_wing`,`c`.`wing` AS `wing`,`c`.`id_room` AS `id_room`,`c`.`room` AS `room`,`c`.`bed` AS `bed`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y') AS `t0_day`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`a`.`t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t1_date`,date_format(from_unixtime((`a`.`t2` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t2_date`,date_format(from_unixtime((`a`.`t3` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t3_date`,`a`.`accept_time` AS `accept_time`,`a`.`response_time` AS `response_time`,`a`.`activity_time` AS `activity_time`,`a`.`total_time` AS `total_time`,concat('',sec_to_time(`a`.`accept_time`)) AS `accept`,concat('',sec_to_time(`a`.`response_time`)) AS `response`,concat('',sec_to_time(`a`.`activity_time`)) AS `activity`,concat('',sec_to_time(`a`.`total_time`)) AS `total`,`a`.`handset_attendances` AS `handset_attendances`,`a`.`card_attendances` AS `card_attendances` from (((((((`events` `a` join `event_types` `b` on((`a`.`id_event_type` = `b`.`id_event_type`))) join `view_beds` `c` on((`a`.`id_bed` = `c`.`id_bed`))) join `event_categories` `d` on((`b`.`id_event_category` = `d`.`id_event_category`))) join `event_sources` `es0` on((`a`.`t0_event_source` = `es0`.`id_event_source`))) left join `event_sources` `es1` on((`a`.`t1_event_source` = `es1`.`id_event_source`))) left join `event_sources` `es2` on((`a`.`t2_event_source` = `es2`.`id_event_source`))) left join `event_sources` `es3` on((`a`.`t3_event_source` = `es3`.`id_event_source`)));

# -- add id_staff_group and task to msf_log
ALTER TABLE `msf_log` 
ADD COLUMN `id_staff_group` INT NULL AFTER `id_msf_state`,
ADD COLUMN `task` VARCHAR(45) NULL,
ADD INDEX `fk_msf_log_6_idx` (`id_staff_group` ASC),
ADD INDEX `idx_task` (`task` ASC);
ALTER TABLE `msf_log` 
ADD CONSTRAINT `fk_msf_log_6`
  FOREIGN KEY (`id_staff_group`)
  REFERENCES `staff_groups` (`id_staff_group`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;

DROP TRIGGER msf_log_after_update;

UPDATE msf_log a 
INNER JOIN events b ON a.id_event=b.id_event
INNER JOIN bed_msf_actions c ON c.id_bed=b.id_bed AND c.id_event_type=b.id_event_type
INNER JOIN msf_rrt_setup d ON d.id_msf_rrt_setup=c.id_msf_rrt_setup
SET a.id_staff_group=d.id_rrt_staff_group;

DELIMITER $$

CREATE DEFINER=`root`@`localhost` TRIGGER msf_log_after_update
AFTER UPDATE
   ON msf_log FOR EACH ROW

BEGIN

	IF NEW.id_event IS NOT NULL THEN
		UPDATE events SET handset_attendances = eventHandsetAttendances(NEW.id_event) WHERE id_event=NEW.id_event;
    ELSEIF NEW.id_transport IS NOT NULL THEN
		UPDATE transports SET
			handset_attendances = transportHandsetAttendances(NEW.id_transport),
			handsets = transportHandsets(NEW.id_transport)
		WHERE id_transport=NEW.id_transport;
    END IF;

END$$

DELIMITER ;

DROP VIEW view_msf_log;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_msf_log` AS select `a`.`id_msf_log` AS `id_msf_log`,`a`.`id_event` AS `id_event`,`a`.`id_msf` AS `id_msf`,`a`.`id_handset` AS `id_handset`,`a`.`id_msf_state` AS `id_msf_state`,`a`.`task` AS `task`,`a`.`s0_t0` AS `s0_t0`,`a`.`s0_t1` AS `s0_t1`,`a`.`s1_t0` AS `s1_t0`,`a`.`s1_t1` AS `s1_t1`,`a`.`s2_t0` AS `s2_t0`,`a`.`s2_t1` AS `s2_t1`,(((`a`.`s0_t1` - `b`.`t0`) / 1000) DIV 1) AS `s0_elapsed`,(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000) DIV 1) AS `s1_elapsed`,(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000) DIV 1) AS `s2_elapsed`,sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) AS `s0_elapsed_fmt`,sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) AS `s1_elapsed_fmt`,sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) AS `s2_elapsed_fmt`,date_format(from_unixtime((`a`.`s0_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s0_date`,date_format(from_unixtime((`a`.`s1_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s1_date`,date_format(from_unixtime((`a`.`s2_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s2_date`,`b`.`t0` AS `t0`,date_format(from_unixtime((`b`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,`g`.`id_event_category` AS `id_event_category`,`g`.`event_category` AS `event_category`,`c`.`id_event_type` AS `id_event_type`,`c`.`event_type` AS `event_type`,`d`.`id_building` AS `id_building`,`d`.`building` AS `building`,`d`.`id_wing` AS `id_wing`,`d`.`wing` AS `wing`,`d`.`room` AS `room`,`d`.`bed` AS `bed`,`e`.`msf_state` AS `msf_state`,`f`.`handset` AS `handset`,`f`.`address` AS `address`,concat(ifnull(`h`.`staff_member`,`f`.`handset`),' [',`e`.`msf_state`,' ',convert((case when (`a`.`id_msf_state` = 1) then sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) when (`a`.`id_msf_state` = 2) then sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) when (`a`.`id_msf_state` = 3) then sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) else '' end) using latin1),']') AS `result`,`h`.`id_staff_member` AS `id_staff_member`,`h`.`registration` AS `registration`,`h`.`staff_member` AS `staff_member` from (((((((`msf_log` `a` join `events` `b` on((`a`.`id_event` = `b`.`id_event`))) join `event_types` `c` on((`b`.`id_event_type` = `c`.`id_event_type`))) join `view_beds` `d` on((`b`.`id_bed` = `d`.`id_bed`))) join `msf_states` `e` on((`a`.`id_msf_state` = `e`.`id_msf_state`))) join `handsets` `f` on((`a`.`id_handset` = `f`.`id_handset`))) join `event_categories` `g` on((`c`.`id_event_category` = `g`.`id_event_category`))) left join `staff_members` `h` on((`a`.`id_staff_member` = `h`.`id_staff_member`)));

DROP VIEW view_beds;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_beds` AS select `c`.`id_building` AS `id_building`,`c`.`building` AS `building`,`c`.`id_wing` AS `id_wing`,`c`.`wing` AS `wing`,`a`.`id_room` AS `id_room`,`b`.`room` AS `room`,`b`.`beds` AS `beds`,`a`.`id_bed` AS `id_bed`,`a`.`bed` AS `bed`,`a`.`id_sector` AS `id_sector`,`d`.`sector` AS `sector`,`c`.`r4` AS `r4_wing`,`c`.`r5_ext` AS `r5_ext_wing`,`b`.`r4` AS `r4_room`,`b`.`r5_ext` AS `r5_ext_room`,`a`.`r4` AS `r4`,`a`.`r5_ext` AS `r5_ext`,`a`.`id_mv_bed` AS `id_mv_bed`,`a`.`extension` AS `extension`,`a`.`hl7` AS `hl7`,`a`.`smart_hospitality` AS `smart_hospitality`,`a`.`id_reader` AS `id_reader`,`a`.`transport_max_time` AS `transport_max_time`,`e`.`patient_name` AS `patient_name`,date_format(`e`.`birth_date`,'%d/%m/%Y') AS `birth_date`,`e`.`id_service` AS `id_service`,`e`.`id_mv` AS `id_mv`,`e`.`operations` AS `operations`,`e`.`state` AS `state`,`e`.`c_state` AS `c_state`,`e`.`last_id_mv` AS `last_id_mv`,`e`.`last_operations` AS `last_operations`,`e`.`last_state` AS `last_state`,`e`.`last_c_state` AS `last_c_state`,(select group_concat(concat(`e`.`event_type`,':',`t`.`task`) order by `e`.`event_type` ASC separator ',') from ((`bed_event_tasks` `x` left join `event_types` `e` on((`e`.`id_event_type` = `x`.`id_event_type`))) left join `tasks` `t` on((`t`.`id_task` = `x`.`id_task`))) where (`x`.`id_bed` = `a`.`id_bed`) group by `x`.`id_bed`) AS `event_tasks`,(select concat('{',group_concat(concat('"',`e`.`id_event_type`,'":',`t`.`id_task`) order by `e`.`id_event_type` ASC separator ','),'}') from ((`bed_event_tasks` `x` left join `event_types` `e` on((`e`.`id_event_type` = `x`.`id_event_type`))) left join `tasks` `t` on((`t`.`id_task` = `x`.`id_task`))) where (`x`.`id_bed` = `a`.`id_bed`) group by `x`.`id_bed`) AS `event_tasks_json` from ((((`beds` `a` join `view_rooms` `b` on((`a`.`id_room` = `b`.`id_room`))) join `view_wings` `c` on((`b`.`id_wing` = `c`.`id_wing`))) left join `sectors` `d` on((`a`.`id_sector` = `d`.`id_sector`))) left join `services` `e` on((`a`.`id_service` = `e`.`id_service`)));

# -- data_label for queue monitoring
ALTER TABLE `staff_members` 
ADD COLUMN `data_label` VARCHAR(255) NULL;

DROP VIEW view_staff_members;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_staff_members` AS select `a`.`id_staff_member` AS `id_staff_member`,`a`.`staff_member` AS `staff_member`,`a`.`registration` AS `registration`,`a`.`pager` AS `pager`,`a`.`card` AS `card`,`a`.`remarks` AS `remarks`,`a`.`last_task` AS `last_task`,`a`.`login_data` AS `login_data`,`a`.`data_label` AS `data_label`,`CAST_TO_BIT`(if((count((`c`.`id_staff_group_type` = 1)) > 0),1,0)) AS `transport`,group_concat(`c`.`staff_group` order by `c`.`staff_group` ASC separator ',') AS `groups`,group_concat(`c`.`id_staff_group` order by `c`.`id_staff_group` ASC separator ',') AS `id_groups` from ((`staff_members` `a` left join `staff_member_groups` `b` on((`a`.`id_staff_member` = `b`.`id_staff_member`))) left join `staff_groups` `c` on((`b`.`id_staff_group` = `c`.`id_staff_group`))) group by `a`.`id_staff_member` order by `a`.`staff_member`;

# -- user preferences: event_types (replacing event_categories)
CREATE TABLE `user_event_types` (
  `id_user_event_type` int(11) NOT NULL AUTO_INCREMENT,
  `id_user` int(11) NOT NULL,
  `id_event_type` int(11) NOT NULL,
  PRIMARY KEY (`id_user_event_type`),
  UNIQUE KEY `UNIQUE` (`id_user`,`id_event_type`),
  KEY `fk_user_event_types_1_idx` (`id_user`),
  KEY `fk_user_event_types_2_idx` (`id_event_type`),
  CONSTRAINT `fk_user_event_types_1` FOREIGN KEY (`id_user`) REFERENCES `users` (`id_user`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_user_event_types_2` FOREIGN KEY (`id_event_type`) REFERENCES `event_types` (`id_event_type`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;

DELETE FROM user_event_types;
INSERT INTO user_event_types (id_user, id_event_type)
SELECT a.id_user, b.id_event_type
FROM view_users a
LEFT JOIN event_types b ON FIND_IN_SET(b.id_event_category, a.id_event_categories)
WHERE b.id_event_type IS NOT NULL;

# -- safe to drop user_event_categories
DROP TABLE user_event_categories;

DROP VIEW view_users;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_users` AS select `a`.`id_user` AS `id_user`,`a`.`id_user_rights` AS `id_user_rights`,`a`.`login` AS `login`,`a`.`md5_pwd` AS `md5_pwd`,`a`.`name` AS `name`,`a`.`preferences` AS `preferences`,`b`.`user_rights` AS `user_rights`,group_concat(distinct `f`.`alarm_type` order by `f`.`alarm_type` ASC separator ',') AS `alarm_types`,group_concat(distinct `f`.`id_alarm_type` order by `f`.`id_alarm_type` ASC separator ',') AS `id_alarm_types`,group_concat(distinct `h`.`id_bed` order by `h`.`id_bed` ASC separator ',') AS `id_beds`,group_concat(distinct `j`.`staff_group` order by `j`.`staff_group` ASC separator ',') AS `staff_groups`,group_concat(distinct `i`.`id_staff_group` order by `i`.`id_staff_group` ASC separator ',') AS `id_staff_groups`,group_concat(distinct `l`.`id_event_type` order by `l`.`id_event_type` ASC separator ',') AS `id_event_types` from (((((((((`users` `a` join `user_rights` `b` on((`a`.`id_user_rights` = `b`.`id_user_rights`))) left join `user_alarm_types` `e` on((`a`.`id_user` = `e`.`id_user`))) left join `alarm_types` `f` on((`e`.`id_alarm_type` = `f`.`id_alarm_type`))) left join `user_beds` `g` on((`a`.`id_user` = `g`.`id_user`))) left join `beds` `h` on((`g`.`id_bed` = `h`.`id_bed`))) left join `user_staff_groups` `i` on((`i`.`id_user` = `a`.`id_user`))) left join `staff_groups` `j` on((`i`.`id_staff_group` = `i`.`id_staff_group`))) left join `user_event_types` `k` on((`k`.`id_user` = `a`.`id_user`))) left join `event_types` `l` on((`k`.`id_event_type` = `l`.`id_event_type`))) group by `a`.`id_user`;

# -- new alarm_type: NO_AGENT
UPDATE alarm_types SET alarm_type = REPLACE(alarm_type, 'TRR', 'TRM');
INSERT INTO `alarm_types` (`id_alarm_type`, `alarm_type`) VALUES ('28', 'TRM: tarefa sem agente logado');

# -- ADD id_room, id_bed for src/dst locations
DROP VIEW view_transports;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_transports` AS select `a`.`id_transport` AS `id_transport`,`a`.`id_patient` AS `id_patient`,`a`.`patient_name` AS `patient_name`,`a`.`requester_name` AS `requester_name`,`b`.`transport_type` AS `transport_type`,`c`.`transport_reason` AS `transport_reason`,`a`.`id_transport_type` AS `id_transport_type`,`a`.`id_transport_reason` AS `id_transport_reason`,`a`.`t0` AS `t0`,`a`.`priority` AS `priority`,`a`.`biohazard` AS `biohazard`,`es0`.`event_source` AS `t0_event_source`,`a`.`t0_event_source` AS `id_t0_event_source`,`a`.`t0_event_data` AS `t0_event_data`,`a`.`t1` AS `t1`,`es1`.`event_source` AS `t1_event_source`,`a`.`t1_event_source` AS `id_t1_event_source`,`a`.`t1_event_data` AS `t1_event_data`,`a`.`t2` AS `t2`,`es2`.`event_source` AS `t2_event_source`,`a`.`t2_event_source` AS `id_t2_event_source`,`a`.`t2_event_data` AS `t2_event_data`,`a`.`t3` AS `t3`,`es3`.`event_source` AS `t3_event_source`,`a`.`t3_event_source` AS `id_t3_event_source`,`a`.`t3_event_data` AS `t3_event_data`,`a`.`t4` AS `t4`,`es4`.`event_source` AS `t4_event_source`,`a`.`t4_event_source` AS `id_t4_event_source`,`a`.`t4_event_data` AS `t4_event_data`,`a`.`cancel_reason` AS `cancel_reason`,`d`.`id_building` AS `id_building0`,`d`.`building` AS `building0`,`d`.`id_wing` AS `id_wing0`,`d`.`wing` AS `wing0`,`d`.`id_room` AS `id_room0`,`d`.`room` AS `room0`,`d`.`id_bed` AS `id_bed0`,`d`.`bed` AS `bed0`,`d`.`id_sector` AS `id_sector0`,`d`.`sector` AS `sector0`,`e`.`id_building` AS `id_building1`,`e`.`building` AS `building1`,`e`.`id_wing` AS `id_wing1`,`e`.`wing` AS `wing1`,`e`.`id_room` AS `id_room1`,`e`.`room` AS `room1`,`e`.`id_bed` AS `id_bed1`,`e`.`bed` AS `bed1`,`e`.`id_sector` AS `id_sector1`,`e`.`sector` AS `sector1`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`a`.`t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t1_date`,date_format(from_unixtime((`a`.`t2` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t2_date`,date_format(from_unixtime((`a`.`t3` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t3_date`,date_format(from_unixtime((`a`.`t4` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t4_date`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y') AS `t0_day`,date_format(from_unixtime((`a`.`t0` / 1000)),'%H:%i:%s') AS `t0_time`,if((date_format(from_unixtime((`a`.`t0` / 1000)),'%H:%i:%s') between '07:00:00' and '18:59:59'),0,1) AS `shift`,`a`.`allocation_time` AS `allocation_time`,`a`.`accept_time` AS `accept_time`,`a`.`response_time` AS `response_time`,`a`.`activity_time` AS `activity_time`,`a`.`total_time` AS `total_time`,concat('',sec_to_time(`a`.`allocation_time`)) AS `allocation`,concat('',sec_to_time(`a`.`accept_time`)) AS `accept`,concat('',sec_to_time(`a`.`response_time`)) AS `response`,concat('',sec_to_time(`a`.`activity_time`)) AS `activity`,concat('',sec_to_time(`a`.`total_time`)) AS `total`,`a`.`handsets` AS `handsets`,`a`.`handset_attendances` AS `handset_attendances`,`a`.`remarks` AS `remarks` from (((((((((`transports` `a` join `transport_types` `b` on((`a`.`id_transport_type` = `b`.`id_transport_type`))) join `transport_reasons` `c` on((`a`.`id_transport_reason` = `c`.`id_transport_reason`))) join `view_beds` `d` on((`a`.`id_bed0` = `d`.`id_bed`))) join `view_beds` `e` on((`a`.`id_bed1` = `e`.`id_bed`))) join `event_sources` `es0` on((`a`.`t0_event_source` = `es0`.`id_event_source`))) left join `event_sources` `es1` on((`a`.`t1_event_source` = `es1`.`id_event_source`))) left join `event_sources` `es2` on((`a`.`t2_event_source` = `es2`.`id_event_source`))) left join `event_sources` `es3` on((`a`.`t3_event_source` = `es3`.`id_event_source`))) left join `event_sources` `es4` on((`a`.`t4_event_source` = `es4`.`id_event_source`)));

# -- fix view_users (lots of group_concat(distinct ...) and left joins causing unacceptable delays)
DROP VIEW view_users;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_users` AS select `a`.`id_user` AS `id_user`,`a`.`id_user_rights` AS `id_user_rights`,`a`.`login` AS `login`,`a`.`md5_pwd` AS `md5_pwd`,`a`.`name` AS `name`,`a`.`preferences` AS `preferences`,`b`.`user_rights` AS `user_rights`,(select group_concat(`y`.`alarm_type` order by `y`.`alarm_type` ASC separator ',') from (`user_alarm_types` `x` join `alarm_types` `y` on((`x`.`id_alarm_type` = `y`.`id_alarm_type`))) where (`x`.`id_user` = `a`.`id_user`)) AS `alarm_types`,(select group_concat(`x`.`id_alarm_type` order by `x`.`id_alarm_type` ASC separator ',') from (`user_alarm_types` `x` join `alarm_types` `y` on((`x`.`id_alarm_type` = `y`.`id_alarm_type`))) where (`x`.`id_user` = `a`.`id_user`)) AS `id_alarm_types`,(select group_concat(`x`.`id_bed` order by `x`.`id_bed` ASC separator ',') from (`user_beds` `x` join `beds` `y` on((`x`.`id_bed` = `y`.`id_bed`))) where (`x`.`id_user` = `a`.`id_user`)) AS `id_beds`,(select group_concat(`y`.`staff_group` order by `y`.`staff_group` ASC separator ',') from (`user_staff_groups` `x` join `staff_groups` `y` on((`x`.`id_staff_group` = `y`.`id_staff_group`))) where (`x`.`id_user` = `a`.`id_user`)) AS `staff_groups`,(select group_concat(`x`.`id_staff_group` order by `x`.`id_staff_group` ASC separator ',') from (`user_staff_groups` `x` join `staff_groups` `y` on((`x`.`id_staff_group` = `y`.`id_staff_group`))) where (`x`.`id_user` = `a`.`id_user`)) AS `id_staff_groups`,(select group_concat(`x`.`id_event_type` order by `x`.`id_event_type` ASC separator ',') from (`user_event_types` `x` join `event_types` `y` on((`x`.`id_event_type` = `y`.`id_event_type`))) where (`x`.`id_user` = `a`.`id_user`)) AS `id_event_types` from (`users` `a` join `user_rights` `b` on((`a`.`id_user_rights` = `b`.`id_user_rights`)));

# -- RRT is deprecated in scripts
UPDATE text_applications SET `code`=REPLACE(`code`,'RRT','HTM');

# -- CC VERSION 8 ^

# -- NEW VERSION: 9

# -- `staff_members` counters + remove staff data from `handsets`
ALTER TABLE `staff_members` 
ADD COLUMN `timeouts` INT NULL DEFAULT 0 AFTER `data_label`,
ADD COLUMN `rejections` INT NULL DEFAULT 0 AFTER `timeouts`,
ADD COLUMN `calls` INT NULL DEFAULT 0 AFTER `rejections`,
ADD COLUMN `login_time` BIGINT NULL AFTER `calls`,
ADD COLUMN `pause_limit` BIGINT NULL AFTER `login_time`,
DROP INDEX `last_task` ,
ADD INDEX `last_task_IDX` (`last_task` ASC),
ADD INDEX `timeouts_IDX` (`timeouts` ASC),
ADD INDEX `rejections_IDX` (`rejections` ASC),
ADD INDEX `calls_IDX` (`calls` ASC);

UPDATE staff_members a
INNER JOIN handsets b ON a.id_staff_member=b.id_staff_member
SET a.pause_limit=b.pause_limit, a.login_time=b.login_time;

ALTER TABLE `handsets` 
DROP COLUMN `pause_limit`,
DROP COLUMN `login_time`;

DROP VIEW view_handsets;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_handsets` AS select `a`.`id_handset` AS `id_handset`,`a`.`address` AS `address`,`a`.`handset` AS `handset`,concat(`a`.`handset`,' (',`a`.`address`,')') AS `handset_desc`,`a`.`alarm_battery_level` AS `alarm_battery_level`,`a`.`alarm_signal_errors` AS `alarm_signal_errors`,`a`.`check_interval` AS `check_interval`,`a`.`id_msf_alarm_setup` AS `id_msf_alarm_setup`,`a`.`check_time` AS `check_time`,date_format(from_unixtime(((`a`.`check_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `check_date`,concat('',sec_to_time((unix_timestamp(now()) - ((`a`.`check_time` / 1000) DIV 1)))) AS `check_elapsed`,`a`.`battery` AS `battery`,`a`.`charging` AS `charging`,`a`.`rpn0` AS `rpn0`,`a`.`rssi0` AS `rssi0`,`a`.`rpn1` AS `rpn1`,`a`.`rssi1` AS `rssi1`,`a`.`rpn2` AS `rpn2`,`a`.`rssi2` AS `rssi2`,`a`.`rpn3` AS `rpn3`,`a`.`rssi3` AS `rssi3`,`a`.`rpn4` AS `rpn4`,`a`.`rssi4` AS `rssi4`,group_concat(`c`.`broadcast_group` order by `c`.`broadcast_group` ASC separator ',') AS `group_list`,group_concat(`c`.`id_broadcast_group` order by `c`.`broadcast_group` ASC separator ',') AS `group_ids`,group_concat(if((`c`.`id_staff_group_type` = 1),1,0) order by `c`.`broadcast_group` ASC separator ',') AS `group_transports`,(select group_concat(`x`.`id_staff_group` order by `y`.`staff_group` ASC separator ',') from (`staff_member_groups` `x` join `staff_groups` `y` on((`x`.`id_staff_group` = `y`.`id_staff_group`))) where (`x`.`id_staff_member` = `a`.`id_staff_member`) group by `a`.`id_staff_member`) AS `staff_group_ids`,(select group_concat(`y`.`staff_group` order by `y`.`staff_group` ASC separator ',') from (`staff_member_groups` `x` join `staff_groups` `y` on((`x`.`id_staff_group` = `y`.`id_staff_group`))) where (`x`.`id_staff_member` = `a`.`id_staff_member`) group by `a`.`id_staff_member`) AS `staff_group_list`,(select group_concat(`y`.`id_staff_group_type` order by `y`.`staff_group` ASC separator ',') from (`staff_member_groups` `x` join `staff_groups` `y` on((`x`.`id_staff_group` = `y`.`id_staff_group`))) where (`x`.`id_staff_member` = `a`.`id_staff_member`) group by `a`.`id_staff_member`) AS `staff_group_types`,`d`.`login_time` AS `login_time`,`d`.`pause_limit` AS `pause_limit`,concat('',sec_to_time((((`d`.`pause_limit` / 1000) DIV 1) - unix_timestamp(now())))) AS `pause_remaining`,if((sum(if((`c`.`id_staff_group_type` = 1),1,0)) > 0),TRUE,FALSE) AS `has_transport`,date_format(from_unixtime(((`d`.`login_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `login_date`,`d`.`id_staff_member` AS `id_staff_member`,`d`.`registration` AS `registration`,`d`.`staff_member` AS `staff_member` from (((`handsets` `a` left join `handset_groups` `b` on((`a`.`id_handset` = `b`.`id_handset`))) left join `broadcast_groups` `c` on((`b`.`id_broadcast_group` = `c`.`id_broadcast_group`))) left join `staff_members` `d` on((`a`.`id_staff_member` = `d`.`id_staff_member`))) group by `a`.`id_handset`;
DROP VIEW view_handsets2;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_handsets2` AS select `a`.`id_handset` AS `id_handset`,`a`.`address` AS `address`,`a`.`handset` AS `handset`,concat(`a`.`handset`,' (',`a`.`address`,')') AS `handset_desc`,`a`.`alarm_battery_level` AS `alarm_battery_level`,`a`.`alarm_signal_errors` AS `alarm_signal_errors`,`a`.`check_interval` AS `check_interval`,`a`.`id_msf_alarm_setup` AS `id_msf_alarm_setup`,`a`.`check_time` AS `check_time`,date_format(from_unixtime(((`a`.`check_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `check_date`,concat('',sec_to_time((unix_timestamp(now()) - ((`a`.`check_time` / 1000) DIV 1)))) AS `check_elapsed`,`a`.`battery` AS `battery`,`a`.`charging` AS `charging`,`a`.`rpn0` AS `rpn0`,`a`.`rssi0` AS `rssi0`,`a`.`rpn1` AS `rpn1`,`a`.`rssi1` AS `rssi1`,`a`.`rpn2` AS `rpn2`,`a`.`rssi2` AS `rssi2`,`a`.`rpn3` AS `rpn3`,`a`.`rssi3` AS `rssi3`,`a`.`rpn4` AS `rpn4`,`a`.`rssi4` AS `rssi4`,group_concat(`c`.`staff_group` order by `c`.`staff_group` ASC separator ',') AS `group_list`,group_concat(`c`.`id_staff_group` order by `c`.`staff_group` ASC separator ',') AS `group_ids`,group_concat(if((`c`.`id_staff_group_type` = 1),1,0) order by `c`.`staff_group` ASC separator ',') AS `group_transports`,`d`.`login_time` AS `login_time`,`d`.`pause_limit` AS `pause_limit`,concat('',sec_to_time((((`d`.`pause_limit` / 1000) DIV 1) - unix_timestamp(now())))) AS `pause_remaining`,if((sum(if((`c`.`id_staff_group_type` = 1),1,0)) > 0),TRUE,FALSE) AS `has_transport`,date_format(from_unixtime(((`d`.`login_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `login_date`,`d`.`id_staff_member` AS `id_staff_member`,`d`.`registration` AS `registration`,`d`.`staff_member` AS `staff_member` from (((`handsets` `a` join `staff_member_groups` `b` on((`a`.`id_staff_member` = `b`.`id_staff_member`))) left join `staff_groups` `c` on((`b`.`id_staff_group` = `c`.`id_staff_group`))) left join `staff_members` `d` on((`a`.`id_staff_member` = `d`.`id_staff_member`))) group by `a`.`id_handset`,`a`.`id_staff_member`;
DROP VIEW view_staff_members;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_staff_members` AS select `a`.`id_staff_member` AS `id_staff_member`,`a`.`staff_member` AS `staff_member`,`a`.`registration` AS `registration`,`a`.`pager` AS `pager`,`a`.`card` AS `card`,`a`.`remarks` AS `remarks`,`a`.`last_task` AS `last_task`,`a`.`login_data` AS `login_data`,`a`.`data_label` AS `data_label`,`a`.`timeouts` AS `timeouts`,`a`.`rejections` AS `rejections`,`a`.`calls` AS `calls`,`a`.`login_time` AS `login_time`,`a`.`pause_limit` AS `pause_limit`,sum(if((`c`.`id_staff_group_type` = 1),1,0)) AS `transport`,group_concat(`c`.`staff_group` order by `c`.`staff_group` ASC separator ',') AS `groups`,group_concat(`c`.`id_staff_group` order by `c`.`id_staff_group` ASC separator ',') AS `id_groups` from ((`staff_members` `a` left join `staff_member_groups` `b` on((`a`.`id_staff_member` = `b`.`id_staff_member`))) left join `staff_groups` `c` on((`b`.`id_staff_group` = `c`.`id_staff_group`))) group by `a`.`id_staff_member` order by `a`.`staff_member`;
UPDATE staff_members SET timeouts=0, rejections=0, calls=0;

# -- task needs more room
ALTER TABLE `tasks` 
CHANGE COLUMN `task` `task` VARCHAR(255) NOT NULL;

# -- found view_tap_rules bug
DROP view view_tap_rules;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_tap_rules` AS select `a`.`id_tap_rule` AS `id_tap_rule`,`a`.`tap_rule` AS `tap_rule`,`a`.`format` AS `format`,`a`.`format_cancel` AS `format_cancel`,group_concat(concat('[',`b`.`offset`,'s: ',`b`.`pagers`,']') order by `b`.`id_tap_step` ASC separator ',') AS `steps`,`c`.`cancel_pagers` AS `cancel_pagers` from ((`tap_rules` `a` left join `view_tap_steps` `b` on((`a`.`id_tap_rule` = `b`.`id_tap_rule`))) left join `view_tap_cancel_pagers` `c` on((`a`.`id_tap_rule` = `c`.`id_tap_rule`))) group by `a`.`id_tap_rule`;

# -- found bug width negative time values in view_msf_log / view_msf_log2:
drop view view_msf_log;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_msf_log` AS select `a`.`id_msf_log` AS `id_msf_log`,`a`.`id_event` AS `id_event`,`a`.`id_msf` AS `id_msf`,`a`.`id_handset` AS `id_handset`,`a`.`id_msf_state` AS `id_msf_state`,`a`.`task` AS `task`,`a`.`s0_t0` AS `s0_t0`,`a`.`s0_t1` AS `s0_t1`,`a`.`s1_t0` AS `s1_t0`,`a`.`s1_t1` AS `s1_t1`,`a`.`s2_t0` AS `s2_t0`,`a`.`s2_t1` AS `s2_t1`,(((`a`.`s0_t1` - `b`.`t0`) / 1000) DIV 1) AS `s0_elapsed`,(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000) DIV 1) AS `s1_elapsed`,(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000) DIV 1) AS `s2_elapsed`,sec_to_time(floor((abs((`a`.`s0_t1` - `b`.`t0`)) / 1000))) AS `s0_elapsed_fmt`,sec_to_time(floor((abs((`a`.`s1_t1` - `a`.`s0_t1`)) / 1000))) AS `s1_elapsed_fmt`,sec_to_time(floor((abs((`a`.`s2_t1` - `a`.`s1_t1`)) / 1000))) AS `s2_elapsed_fmt`,date_format(from_unixtime((`a`.`s0_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s0_date`,date_format(from_unixtime((`a`.`s1_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s1_date`,date_format(from_unixtime((`a`.`s2_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s2_date`,`b`.`t0` AS `t0`,date_format(from_unixtime((`b`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,`g`.`id_event_category` AS `id_event_category`,`g`.`event_category` AS `event_category`,`c`.`id_event_type` AS `id_event_type`,`c`.`event_type` AS `event_type`,`d`.`id_building` AS `id_building`,`d`.`building` AS `building`,`d`.`id_wing` AS `id_wing`,`d`.`wing` AS `wing`,`d`.`room` AS `room`,`d`.`bed` AS `bed`,`e`.`msf_state` AS `msf_state`,`f`.`handset` AS `handset`,`f`.`address` AS `address`,concat(ifnull(`h`.`staff_member`,`f`.`handset`),' [',`e`.`msf_state`,' ',convert((case when (`a`.`id_msf_state` = 1) then sec_to_time(floor((abs((`a`.`s0_t1` - `b`.`t0`)) / 1000))) when (`a`.`id_msf_state` = 2) then sec_to_time(floor((abs((`a`.`s1_t1` - `a`.`s0_t1`)) / 1000))) when (`a`.`id_msf_state` = 3) then sec_to_time(floor((abs((`a`.`s2_t1` - `a`.`s1_t1`)) / 1000))) else '' end) using latin1),']') AS `result`,`h`.`id_staff_member` AS `id_staff_member`,`h`.`registration` AS `registration`,`h`.`staff_member` AS `staff_member` from (((((((`msf_log` `a` join `events` `b` on((`a`.`id_event` = `b`.`id_event`))) join `event_types` `c` on((`b`.`id_event_type` = `c`.`id_event_type`))) join `view_beds` `d` on((`b`.`id_bed` = `d`.`id_bed`))) join `msf_states` `e` on((`a`.`id_msf_state` = `e`.`id_msf_state`))) join `handsets` `f` on((`a`.`id_handset` = `f`.`id_handset`))) join `event_categories` `g` on((`c`.`id_event_category` = `g`.`id_event_category`))) left join `staff_members` `h` on((`a`.`id_staff_member` = `h`.`id_staff_member`)));
drop view view_msf_log2;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_msf_log2` AS select `a`.`id_msf_log` AS `id_msf_log`,`a`.`id_transport` AS `id_transport`,`b`.`id_patient` AS `id_patient`,`b`.`patient_name` AS `patient_name`,`b`.`requester_name` AS `requester_name`,`a`.`id_msf` AS `id_msf`,`a`.`id_handset` AS `id_handset`,`a`.`id_msf_state` AS `id_msf_state`,`a`.`reject` AS `reject`,`a`.`timeout` AS `timeout`,`a`.`out_of_range` AS `out_of_range`,`a`.`s0_t0` AS `s0_t0`,`a`.`s0_t1` AS `s0_t1`,`a`.`s1_t0` AS `s1_t0`,`a`.`s1_t1` AS `s1_t1`,`a`.`s2_t0` AS `s2_t0`,`a`.`s2_t1` AS `s2_t1`,((abs((`a`.`s0_t1` - `b`.`t0`)) / 1000) DIV 1) AS `s0_elapsed`,((abs((`a`.`s1_t1` - `a`.`s0_t1`)) / 1000) DIV 1) AS `s1_elapsed`,((abs((`a`.`s2_t1` - `a`.`s1_t1`)) / 1000) DIV 1) AS `s2_elapsed`,sec_to_time(floor((abs((`a`.`s0_t1` - `b`.`t0`)) / 1000))) AS `s0_elapsed_fmt`,sec_to_time(floor((abs((`a`.`s1_t1` - `a`.`s0_t1`)) / 1000))) AS `s1_elapsed_fmt`,sec_to_time(floor((abs((`a`.`s2_t1` - `a`.`s1_t1`)) / 1000))) AS `s2_elapsed_fmt`,date_format(from_unixtime((`a`.`s0_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s0_date`,date_format(from_unixtime((`a`.`s1_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s1_date`,date_format(from_unixtime((`a`.`s2_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s2_date`,`b`.`t0` AS `t0`,date_format(from_unixtime((`b`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`b`.`t0` / 1000)),'%H:%i:%s') AS `t0_time`,if((date_format(from_unixtime((`b`.`t0` / 1000)),'%H:%i:%s') between '07:00:00' and '18:59:59'),0,1) AS `shift`,`b`.`id_transport_type` AS `id_transport_type`,`c`.`transport_type` AS `transport_type`,`b`.`id_transport_reason` AS `id_transport_reason`,`d`.`transport_reason` AS `transport_reason`,`e`.`id_building` AS `id_building0`,`e`.`building` AS `building0`,`e`.`id_wing` AS `id_wing0`,`e`.`wing` AS `wing0`,`e`.`room` AS `room0`,`e`.`bed` AS `bed0`,`e`.`sector` AS `sector0`,`e`.`id_sector` AS `id_sector0`,`f`.`id_building` AS `id_building1`,`f`.`building` AS `building1`,`f`.`id_wing` AS `id_wing1`,`f`.`wing` AS `wing1`,`f`.`room` AS `room1`,`f`.`bed` AS `bed1`,`f`.`sector` AS `sector1`,`f`.`id_sector` AS `id_sector1`,`g`.`msf_state` AS `msf_state`,`h`.`handset` AS `handset`,`h`.`address` AS `address`,concat(`h`.`address`,' (',ifnull(`i`.`staff_member`,`h`.`handset`),')') AS `handset_result`,concat(ifnull(`i`.`staff_member`,`h`.`handset`),' [',`g`.`msf_state`,' ',convert((case when (`a`.`id_msf_state` = 1) then sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) when (`a`.`id_msf_state` = 2) then sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) when (`a`.`id_msf_state` = 3) then sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) else '' end) using latin1),']') AS `result`,`i`.`id_staff_member` AS `id_staff_member`,`i`.`registration` AS `registration`,`i`.`staff_member` AS `staff_member`,if(((`b`.`t4_event_source` = 7) or ((`b`.`t4_event_source` = 5) and isnull(`b`.`cancel_reason`))),TRUE,FALSE) AS `transport_finished` from ((((((((`msf_log` `a` join `transports` `b` on((`a`.`id_transport` = `b`.`id_transport`))) join `transport_types` `c` on((`b`.`id_transport_type` = `c`.`id_transport_type`))) join `transport_reasons` `d` on((`b`.`id_transport_reason` = `d`.`id_transport_reason`))) join `view_beds` `e` on((`b`.`id_bed0` = `e`.`id_bed`))) join `view_beds` `f` on((`b`.`id_bed1` = `f`.`id_bed`))) join `msf_states` `g` on((`a`.`id_msf_state` = `g`.`id_msf_state`))) join `handsets` `h` on((`a`.`id_handset` = `h`.`id_handset`))) left join `staff_members` `i` on((`a`.`id_staff_member` = `i`.`id_staff_member`)));


# -- MIGRATION v
DELIMITER $$
CREATE DEFINER=`root`@`localhost` PROCEDURE `BeforeUpgrade`()
BEGIN
drop temporary table if exists `migration`;
create temporary table `migration`(
id_bed int, 
id_event_type int, 
old_action varchar(255),
id_action int,
label varchar(255)
);
insert into migration
select id_bed, id_event_type, 'R', a.id_msf_rrt_setup, msf_rrt_setup from bed_msf_actions
a inner join msf_rrt_setup b ON a.id_msf_rrt_setup=b.id_msf_rrt_setup
union all
select id_bed, id_event_type, 'P', a.id_tap_rule, tap_rule from bed_tap_actions a
inner join tap_rules b on a.id_tap_rule = b.id_tap_rule;

drop temporary table if exists `new_actions`;
create temporary table `new_actions` (
id_bed int, id_event_type int, label varchar(255), ids varchar(50)
);
insert into new_actions
select id_bed, id_event_type, 
group_concat(CONCAT(old_action,':',label) order by old_action separator '+') AS label,
group_concat(CONCAT(old_action,id_action) order by old_action) AS ids
from migration
group by id_bed,id_event_type;

delete from bed_event_tasks;
alter table bed_event_tasks auto_increment=1;

delete from tasks;
alter table tasks auto_increment=1;
alter table actions auto_increment=1;

delete from staff_groups WHERE id_staff_group <> 1;
alter table staff_groups auto_increment=1;

delete from staff_members WHERE remarks is null;
alter table staff_members auto_increment=1;

drop table if exists `migration_log`;
create table `migration_log`(
id INT NOT NULL AUTO_INCREMENT,
PRIMARY KEY (id),
log varchar(255)
);
END$$
DELIMITER ;

DELIMITER $$
CREATE DEFINER=`root`@`localhost` PROCEDURE `AfterUpgrade`()
BEGIN
drop table if exists migration_log;
END$$
DELIMITER ;

DELIMITER $$
CREATE DEFINER=`root`@`localhost` FUNCTION `migrateHandsetGroup`(id INT) RETURNS int(11)
    READS SQL DATA
BEGIN

DECLARE addr VARCHAR(255);
DECLARE hset VARCHAR(255);
DECLARE finished INTEGER DEFAULT 0;
DECLARE cur CURSOR FOR 
SELECT address, handset FROM handsets a 
INNER JOIN handset_groups b ON a.id_handset=b.id_handset AND b.id_broadcast_group=id;
DECLARE CONTINUE HANDLER FOR NOT FOUND SET finished = 1;

insert into migration_log (log) 
select concat('Migrating id_broadcast_group: ', id);

-- check if there's already a staff_group created and return it
SET @id_staff_group=NULL;
SELECT 
    a.id_staff_group
INTO @id_staff_group FROM
    staff_groups a
        INNER JOIN
    broadcast_groups b ON a.staff_group = b.broadcast_group
WHERE
    b.id_broadcast_group = id;

IF @id_staff_group IS NOT NULL THEN 
	insert into migration_log (log) 
	select concat('Returning existing id_staff_group: ', @id_staff_group);
	RETURN @id_staff_group;
END IF;

-- create the new staff_group
INSERT INTO staff_groups (staff_group, id_staff_group_type)
SELECT broadcast_group, 0 FROM broadcast_groups WHERE id_broadcast_group = id;

SELECT LAST_INSERT_ID() INTO @id_staff_group;

insert into migration_log (log) 
select concat('Created new id_staff_group: ', @id_staff_group);

-- add staff members
SET finished=0;
OPEN cur; 
curLoop: LOOP
	FETCH cur INTO addr, hset;
	IF finished = 1 THEN 
		LEAVE curLoop;
	END IF;
    SET @registration = CONCAT('R', addr);

	insert into migration_log (log) 
	select concat('Checking: [', addr, ':', hset, ']');    
    
    -- check if the staff_member has already been created
    SET @id_staff_member=NULL;
	SELECT id_staff_member INTO @id_staff_member FROM staff_members WHERE registration = @registration;    
    
    IF @id_staff_member IS NULL THEN
		SET @member = CONCAT(addr, ':', hset);
		insert into migration_log (log) 
		select concat('Creating staff_member for: [', @member, ']');    
    
		-- create the staff member (using the handset name and a 'R' + address as registration)
		INSERT INTO staff_members (staff_member, registration) VALUES (@member,  @registration);
		SELECT LAST_INSERT_ID() INTO @id_staff_member;
		insert into migration_log (log) 
		select concat('New id_staff_member created: ', @id_staff_member);
        -- log he/she in
		UPDATE handsets SET id_staff_member = @id_staff_member WHERE address = addr;
	else
		insert into migration_log (log) 
		select concat('Using existing id_staff_member: ', @id_staff_member);    
	END IF;
    
    -- add the member to the new group
    INSERT INTO staff_member_groups (id_staff_member, id_staff_group) VALUES (@id_staff_member, @id_staff_group);    
	insert into migration_log (log) 
	select concat('Adding: ', @id_staff_member, ' into: ', @id_staff_group);
    
    SET finished=0;
END LOOP curLoop;
CLOSE cur;

-- returns the new group    
RETURN @id_staff_group;

END$$
DELIMITER ;

# -- BeforeUpgrade SP removes all staff_members with null remarks
UPDATE staff_members SET remarks='' WHERE remarks IS NULL;

# -- logs out all agents
UPDATE handsets SET id_staff_member=NULL;

# -- MIGRATION ^
# -- run com.sh.multitone.server.upgrade.Upgrade
# -- AFTER MIGRATION:
DROP TABLE bed_msf_actions;
DROP TABLE msf_rrt_setup;
DROP TABLE bed_tap_actions;
DROP TABLE tap_step_pagers;
DROP TABLE tap_cancel_pagers;
DROP TABLE tap_steps;
DROP TABLE tap_rules;
DROP TABLE handset_groups;
DROP TABLE broadcast_groups;
DROP VIEW IF EXISTS pagers;
DROP VIEW view_broadcast_groups;
DROP VIEW IF EXISTS view_handsets2;
DROP VIEW view_tap_cancel_pagers;
DROP VIEW view_tap_rules;
DROP VIEW view_tap_steps;
DROP PROCEDURE IF EXISTS test_data;
DROP VIEW view_handsets;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_handsets` AS select `a`.`id_handset` AS `id_handset`,`a`.`address` AS `address`,`a`.`handset` AS `handset`,concat(`a`.`handset`,' (',`a`.`address`,')') AS `handset_desc`,`a`.`alarm_battery_level` AS `alarm_battery_level`,`a`.`alarm_signal_errors` AS `alarm_signal_errors`,`a`.`check_interval` AS `check_interval`,`a`.`id_msf_alarm_setup` AS `id_msf_alarm_setup`,`a`.`check_time` AS `check_time`,date_format(from_unixtime(((`a`.`check_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `check_date`,concat('',sec_to_time((unix_timestamp(now()) - ((`a`.`check_time` / 1000) DIV 1)))) AS `check_elapsed`,`a`.`battery` AS `battery`,`a`.`charging` AS `charging`,`a`.`rpn0` AS `rpn0`,`a`.`rssi0` AS `rssi0`,`a`.`rpn1` AS `rpn1`,`a`.`rssi1` AS `rssi1`,`a`.`rpn2` AS `rpn2`,`a`.`rssi2` AS `rssi2`,`a`.`rpn3` AS `rpn3`,`a`.`rssi3` AS `rssi3`,`a`.`rpn4` AS `rpn4`,`a`.`rssi4` AS `rssi4`,`b`.`id_staff_member` AS `id_staff_member`,`b`.`staff_member` AS `staff_member`,`b`.`registration` AS `registration`,`b`.`login_time` AS `login_time`,`b`.`pause_limit` AS `pause_limit`,date_format(from_unixtime(((`b`.`login_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `login_date`,group_concat(if((`d`.`id_staff_group_type` = 1),1,0) order by `d`.`staff_group` ASC separator ',') AS `group_transports`,(select group_concat(`x`.`id_staff_group` order by `y`.`staff_group` ASC separator ',') from (`staff_member_groups` `x` join `staff_groups` `y` on((`x`.`id_staff_group` = `y`.`id_staff_group`))) where (`x`.`id_staff_member` = `a`.`id_staff_member`) group by `a`.`id_staff_member`) AS `staff_group_ids`,(select group_concat(`y`.`staff_group` order by `y`.`staff_group` ASC separator ',') from (`staff_member_groups` `x` join `staff_groups` `y` on((`x`.`id_staff_group` = `y`.`id_staff_group`))) where (`x`.`id_staff_member` = `a`.`id_staff_member`) group by `a`.`id_staff_member`) AS `staff_group_list`,(select group_concat(`y`.`id_staff_group_type` order by `y`.`staff_group` ASC separator ',') from (`staff_member_groups` `x` join `staff_groups` `y` on((`x`.`id_staff_group` = `y`.`id_staff_group`))) where (`x`.`id_staff_member` = `a`.`id_staff_member`) group by `a`.`id_staff_member`) AS `staff_group_types`,concat('',sec_to_time((((`b`.`pause_limit` / 1000) DIV 1) - unix_timestamp(now())))) AS `pause_remaining`,if((sum(if((`d`.`id_staff_group_type` = 1),1,0)) > 0),TRUE,FALSE) AS `has_transport` from (((`handsets` `a` left join `staff_members` `b` on((`a`.`id_staff_member` = `b`.`id_staff_member`))) left join `staff_member_groups` `c` on((`b`.`id_staff_member` = `c`.`id_staff_member`))) left join `staff_groups` `d` on((`c`.`id_staff_group` = `d`.`id_staff_group`))) group by `a`.`id_handset`;

# -- default text applications
UPDATE text_applications SET code='var pkgts = com.sh.multitone.server.spectralink.textservice;\nimportPackage(pkgts);\ndefineClass(Menu);\ndefineClass(MenuQuery);\ndefineClass(ItemAction);\ndefineClass(ActionItem);\ndefineClass(DisplayText);\ndefineClass(Prompt);\nvar pkgutil = com.sh.multitone.server.util;\nimportPackage(pkgutil);\n\nvar locations = null;\nvar etypes = null;\ntry {\n    if (ARGS != null) {\n    	if (ARGS.hasOwnProperty(\"locations\") && Array.isArray(ARGS.locations)) {\n    		locations = ARGS.locations;\n    	}\n    	if (ARGS.hasOwnProperty(\"eventTypes\") && Array.isArray(ARGS.eventTypes)) {\n    		etypes = ARGS.eventTypes;\n    	}	\n    }\n} catch (e) {\n	LOG.error(e);\n}\n\nTS.sendMenu(buildApplication());\n\nfunction buildApplication() {		\n	var mqo = {\n		query: function(menu) {\n			var iao = {\n				execute: function(menu, item) {\n					menu.doQuery();\n					TS.sendMenu(menu);\n				}\n			}\n			var ia = new JavaAdapter(pkgts.ItemAction, iao);\n			var refresh = new ActionItem(\"[Atualizar]\", null, ia);\n			menu.addItem(refresh);\n			\n			var events = getAllEvents();\n			var categories = getValidCategories();\n			categories.forEach(function(category) {\n				var count = \" \" + getCategoryCount(events, category.id_event_category);\n				var remaining = TS.ITEM_LENGTH - count.length;\n				var text = leftPad(category.event_category, remaining) + count;\n				var iao = {\n					execute: function(menu, item) {\n						var category = item.data;\n						TS.sendMenu(buildEventTypeMenu(menu, category.id_event_category));\n					}\n				}\n				var ia = new JavaAdapter(pkgts.ItemAction, iao);\n				var item = new ActionItem(text, category, ia);\n				menu.addItem(item);\n			});\n		}\n	}\n	var mq = new JavaAdapter(pkgts.MenuQuery, mqo);\n	var menu = new Menu(TS, null, mq);\n	menu.doQuery();\n	return menu;\n}\n\nfunction buildEventTypeMenu(parent, category) {\n	var mqo = {\n		query: function(menu) {\n			var events = getAllEvents();\n			var eventTypes = getEventTypes(events, category);\n			eventTypes.forEach(function(eventType) {\n				var count = \" \" + getEventTypesCount(events, eventType.get(\"id_event_type\"));\n				var remaining = TS.ITEM_LENGTH - count.length;\n				var text = leftPad(eventType.get(\"event_type\"), remaining) + count;\n				var iao = {\n					execute: function(menu, item) {\n						TS.sendMenu(buildBedsMenu(menu, eventType.get(\"id_event_type\")));\n					}\n				}\n				var ia = new JavaAdapter(pkgts.ItemAction, iao);\n				var item = new ActionItem(text, eventType, ia);\n				menu.addItem(item);\n			});\n		}\n	}\n	var mq = new JavaAdapter(pkgts.MenuQuery, mqo);\n	var menu = new Menu(TS, parent, mq);\n	menu.doQuery();\n	return menu;\n}\n\nfunction buildBedsMenu(parent, eventType) {\n	var mqo = {\n		query: function(menu) {\n			var events = getAllEvents();\n			var eventsByType = getEvents(events, eventType);\n			eventsByType.forEach(function(event) {\n				var bed = event.get(\"bed\");\n				var time = \" \" + event.get(\"elapsed_t2_short\");					\n				var remaining = TS.ITEM_LENGTH - time.length;\n				var room = bed.getRoom();\n				var text = leftPad(room, remaining) + time;\n				var iao = {\n					execute: function(menu, item) {\n						var event = item.data;\n						var eventType = event.get(\"event_type\");\n						var bed = event.get(\"bed\");\n						var text = eventType.getEventType() + \" \" + \n										bed.getBuilding() + \" \" +  \n										bed.getWing() + \" \" +\n										bed.getRoom() + \" \" + \n										bed.getBed() + \" \" + \n										event.get(\"elapsed_t2\");\n						var dt = new DisplayText(menu, text);\n						var iao = {\n							execute: function(menu, item) {\n								TS.sendMenu(menu);\n							}\n						}\n						var ia = new JavaAdapter(pkgts.ItemAction, iao);\n						dt.setAction(\"ok\", ia);\n						TS.sendDisplay(dt);\n					}\n				}\n				var ia = new JavaAdapter(pkgts.ItemAction, iao);\n				var item = new ActionItem(text, event, ia);\n				menu.addItem(item);\n			});\n		}\n	}\n	var mq = new JavaAdapter(pkgts.MenuQuery, mqo);\n	var menu = new Menu(TS, parent, mq);\n	menu.doQuery();\n	return menu;\n}\n\nfunction leftPad(s, len) {\n	var pad = \" \".repeat(len);\n	s = s.substring(0, Math.min(len, s.length()));\n	s = (s + pad).substring(0, len);\n	return s;\n}\n\nfunction findItem(array, item) {\n	for (var i = 0; i < array.length; i++) {\n		LOG.debug(\"testing {} = {}\", array[i], item);\n		if (parseInt(array[i]) == parseInt(item)) {\n			LOG.debug(\"FOUND\");\n			return true;\n		}\n	}\n	return false;\n}\n\nfunction getCategoryCount(events, idCategory) {\n	var count = 0;\n		events.forEach(function(e) {\n			if (locations!= null && !findItem(locations, e.get(\"bed\").getIdBed())) return;\n			if (etypes!= null && !findItem(etypes, e.get(\"event_type\").getIdEventType())) return;\n			if (e.get(\"event_type\").getIdEventCategory() == idCategory) count++;\n		});\n	return count;\n}\n\nfunction getEventTypes(events, idCategory) {\n	var list = [];\n	events.forEach(function(e) {\n		if (locations != null && !findItem(locations, e.get(\"bed\").getIdBed())) return;\n		var et = e.get(\"event_type\");\n		if (etypes != null && !findItem(etypes, et.getIdEventType())) return;\n		if (et.getIdEventCategory() == idCategory && !list.some(function(etype) {\n															return (etype.getIdEventType() == et.getIdEventType());\n														})) {\n			list.push(et);\n		}\n	});\n	return list;\n}\n\nfunction getEventTypesCount(events, idEventType) {\n	var count = 0;\n	events.forEach(function(e) {\n		if (locations != null && !findItem(locations, e.get(\"bed\").getIdBed())) return;\n		if (e.get(\"event_type\").getIdEventType() == idEventType) count++;\n	});\n	return count;\n}\n\nfunction getEvents(events, idEventType) {\n	var list = [];\n	events.forEach(function(e) {\n		if (locations != null && !findItem(locations, e.get(\"bed\").getIdBed())) return;\n		var et = e.get(\"event_type\");\n		if (et.getIdEventType() != idEventType) return;\n		list.push(e);\n	});\n	return list;\n}\n\nfunction getAllEvents() {\n    var list = [];\n    var events = EVENTS.toModelListUnsafe();\n    for (var i = 0; i < events.size(); i++) {\n        list.push(events.get(i));\n    }\n    return list;\n}\n\nfunction getValidCategories() {\n	var con = null;\n	var ps = null;\n	var r = null;\n	\n	try {\n		con = Tools.getCon();\n		var q = \"SELECT id_event_category, event_category AS event_category FROM view_event_categories\";\n		if (etypes !== null) {\n			q+= \" WHERE id_event_type IN (\" + etypes.join() + \")\";\n		}\n		q += \" GROUP BY id_event_category ORDER BY event_category\";\n		ps = con.prepareStatement(q);			\n		LOG.debug(Tools.stripObject(ps));\n		r = ps.executeQuery();\n		var categories = [];\n		while (r.next()) {\n			categories.push({\n				id_event_category: r.getInt(\"id_event_category\"),\n				event_category: r.getString(\"event_category\")\n			});\n		}\n		return categories;\n	} catch (e) {\n		LOG.error(e);\n		return null;\n	} finally {\n		DbUtils.closeQuietly(con, ps, r);\n	}				\n}\n\n' WHERE id_text_application=1;
UPDATE text_applications SET code='var pkg = com.sh.multitone.server.spectralink.textservice;\r\nimportPackage(pkg);\r\ndefineClass(Menu);\r\ndefineClass(MenuQuery);\r\ndefineClass(ItemAction);\r\ndefineClass(ActionItem);\r\ndefineClass(DisplayText);\r\nvar pkgutil = com.sh.multitone.server.util;\r\nimportPackage(pkgutil);\r\n\r\nimportPackage(pkg);\r\ndefineClass(Prompt);\r\n\r\nvar login = HTM.getCurrentLogin(TS.from);\r\nvar po = {\r\n    text: function(text) {\r\n		LOG.info(\"[{}] LOGIN: [{}]\", TS.from, text);\r\n		if (login !== null && text.isEmpty()) {\r\n			if (HTM.logoutHandset(TS.from)) {\r\n				var display = \"[\" + login.getStaff() + \"]: logout realizado com sucesso\";\r\n        		TS.sendDisplay(TS.getFinalMessage(display));\r\n			} else {\r\n				var display = \"[\" + login.getStaff() + \"]: falha ao realizar logout\";\r\n        		TS.sendDisplay(TS.getFinalMessage(display));\r\n			}\r\n		} else {\r\n			var member = HTM.getStaffMember(text);\r\n			if (member === null) {\r\n				var display = \"Falha ao realizar login\";\r\n        		TS.sendDisplay(TS.getFinalMessage(display));\r\n			} else {\r\n				var args = parseLoginData(member.getLoginData());\r\n				doLogin(member, args);\r\n			}\r\n		}\r\n    }\r\n}\r\nvar prompt = new JavaAdapter(pkg.Prompt, po);\r\nprompt.prompt = login === null ? \"Informe o login\" : \r\n            \"[\" + login.getStaff() + \"] Informe o novo login ou em branco para logout\";\r\nprompt.mode = \"numeric\";\r\nTS.sendPrompt(prompt);\r\n\r\nfunction doLogin(member, args) {\r\n	if (args == null || (!args.hasOwnProperty(\'groups\') && !args.hasOwnProperty(\'locations\'))) {\r\n		finishLogin(member, null);\r\n	} else if (args.hasOwnProperty(\'groups\')) {\r\n		groupMenu(member, args);\r\n	} else if (args.hasOwnProperty(\'locations\')) {\r\n		locationsMenu(member, args, args.locations);\r\n	}\r\n}\r\n\r\nfunction finishLogin(member, args) {\r\n	member.setLoginData(args == null ? null : JSON.stringify(args));\r\n	var groupId = (args != null && args.hasOwnProperty(\'group\')) ? args.group : null;	\r\n	var display = HTM.loginHandset(TS.from, member, groupId) ? \r\n		\"[\" + member.getStaff() + \"]: login realizado com sucesso\" : \"Falha ao realizar o login\";\r\n	TS.sendDisplay(TS.getFinalMessage(display));\r\n}\r\n\r\nfunction groupMenu(member, args) {\r\n	var groups = getGroups(args.groups);\r\n	var mqo = {\r\n		query: function(m) {\r\n			groups.forEach(function(g) {\r\n			var iao = {\r\n					execute: function(menu,item) {						\r\n						args.group = g.id_staff_group;\r\n						if (g.locations !== null) {\r\n							locationsMenu(member, args, g.locations);\r\n						} else {\r\n							finishLogin(member, args);\r\n						}\r\n					}\r\n				}\r\n				var ia = new JavaAdapter(pkg.ItemAction, iao);\r\n				var item = new ActionItem(g.staff_group, g, ia);\r\n				menu.addItem(item);\r\n			});\r\n		}\r\n	}\r\n	var mq = new JavaAdapter(pkg.MenuQuery, mqo);\r\n	var menu = new Menu(TS, null, mq);\r\n	menu.doQuery();\r\n	TS.sendMenu(menu);\r\n}\r\n\r\nfunction locationsMenu(member, args, locations) {\r\n	var mqo = {\r\n		query: function(m) {\r\n			locations.forEach(function(l) {\r\n			var iao = {\r\n					execute: function(menu,item) {\r\n						args.location = l;\r\n						member.setDataLabel(l);\r\n						finishLogin(member, args);\r\n					}\r\n				}\r\n				var ia = new JavaAdapter(pkg.ItemAction, iao);\r\n				var item = new ActionItem(l, l, ia);\r\n				menu.addItem(item);\r\n			});\r\n		}\r\n	}\r\n	var mq = new JavaAdapter(pkg.MenuQuery, mqo);\r\n	var menu = new Menu(TS, null, mq);\r\n	menu.doQuery();\r\n	TS.sendMenu(menu);\r\n}\r\n\r\nfunction getGroups(groups) {\r\n	var con = null;\r\n	var s = null;\r\n	var r = null;\r\n	\r\n	var ids = [];\r\n	for (var i = 0; i < groups.length; i++) {\r\n		ids.push(groups[i].id);	\r\n	}\r\n	\r\n	try {\r\n		con = Tools.getCon();\r\n		s = con.createStatement();\r\n		r = s.executeQuery(\"SELECT staff_group, id_staff_group \"\r\n	                    + \"FROM staff_groups \"\r\n		                + \"WHERE id_staff_group IN (\" + ids.join() + \") \"\r\n		                + \"ORDER BY staff_group\");\r\n		var group = [];\r\n		while (r.next()) {\r\n			group.push({\r\n				id_staff_group: r.getInt(\"id_staff_group\"),\r\n				staff_group: r.getString(\"staff_group\"),\r\n				locations: getLocations(groups, r.getInt(\"id_staff_group\"))\r\n			});\r\n		}\r\n		return group;\r\n	} catch (e) {\r\n		LOG.error(e);\r\n		return null;\r\n	} finally {\r\n		DbUtils.closeQuietly(con, s, r);\r\n	}				\r\n}\r\n\r\nfunction getLocations(groups, id) {\r\n	for (var i = 0; i < groups.length; i++) {\r\n		var o = groups[i];\r\n		if (o.id == id) {\r\n			return o.hasOwnProperty(\'locations\') ? o.locations : null;\r\n		}\r\n	}\r\n	return null;\r\n}\r\n\r\nfunction parseLoginData(data) {\r\n	if (data == null || data == \'\') return null;\r\n	try {\r\n		var o = JSON.parse(data);\r\n		try { delete o.group; } catch (e) { }\r\n		try { delete o.location; } catch (e) { }\r\n		return o;\r\n	} catch (e) {\r\n		LOG.error(\"[{}]: {}\", data, e);\r\n		return null;\r\n	}	\r\n}\r\n' WHERE id_text_application=2;
UPDATE text_applications SET code='defineClass(com.sh.multitone.server.spectralink.textservice.DisplayText);\r\nvar response = HTM.handsetStart(TS.from);\r\nLOG.debug(\"{}:{}\", TS.from, response);\r\nvar  dt = TS.getFinalMessage(response);\r\nTS.sendDisplay(dt);' WHERE id_text_application=3;
UPDATE text_applications SET code='defineClass(com.sh.multitone.server.spectralink.textservice.DisplayText);\r\nvar response = HTM.handsetFinish(TS.from);\r\nLOG.debug(\"{}:{}\", TS.from, response);\r\nvar dt = TS.getFinalMessage(response);\r\nTS.sendDisplay(dt);' WHERE id_text_application=4;
UPDATE text_applications SET code='var pkg = com.sh.multitone.server.spectralink.textservice;\r\nimportPackage(pkg);\r\ndefineClass(Menu);\r\ndefineClass(MenuQuery);\r\ndefineClass(ItemAction);\r\ndefineClass(ActionItem);\r\ndefineClass(DisplayText);\r\n\r\nvar current = HTM.getPauseLimit(TS.from);\r\nLOG.debug(\'[\' + TS.from + \':\' + current + \']\');\r\n\r\nvar time = [ 30, 60, 90, 120, 150, 180 ];\r\ntry {\r\n    var now = new Date();\r\n    var t0 = parseTime(ARGS.dayStart);\r\n    var t1 = parseTime(ARGS.dayEnd);\r\n    var d0 = new Date(now.getFullYear(), now.getMonth(), now.getDate(), t0.h, t0.m);\r\n    var d1 = new Date(now.getFullYear(), now.getMonth(), now.getDate(), t1.h, t1.m);\r\n    if (now < d0 || now > d1) {\r\n        time = ARGS.nightMinutes;\r\n    } else {\r\n        time = ARGS.dayMinutes;\r\n    }\r\n} catch (e) {\r\n    LOG.error(e);\r\n}\r\n\r\nif (current === null) {\r\n    var mqo = {\r\n        query: function(m) {\r\n			time.forEach(function(t) {\r\n   		    var iao = {\r\n    		        execute: function(menu,item) {\r\n					    var dt = TS.getFinalMessage(HTM.setPause(TS.from, t));\r\n					    TS.sendDisplay(dt);\r\n    		        }\r\n    		    }\r\n    			var ia = new JavaAdapter(pkg.ItemAction, iao);\r\n				var item = new ActionItem(\"Pausa: \" + t + \"min\", t, ia);\r\n				menu.addItem(item);\r\n			});\r\n        }\r\n    }\r\n    var mq = new JavaAdapter(pkg.MenuQuery, mqo);\r\n	var menu = new Menu(TS, null, mq);\r\n	menu.doQuery();\r\n	TS.sendMenu(menu);\r\n} else {\r\n	var dto = {\r\n	    key: function(key) {\r\n        		if (key.equals(\"ok\")) { // java.lang.String\r\n        			var dt = TS.getFinalMessage(HTM.setPause(TS.from, 0));\r\n        			TS.sendDisplay(dt);\r\n        		} else {\r\n        			TS.sendRelease();\r\n        		}\r\n        }\r\n	}\r\n    var dt = new JavaAdapter(pkg.DisplayText, dto);\r\n    dt.text = \'Ramal em pausa até \' + current + \'. Pressione OK para finalizar a pausa\';\r\n	TS.sendDisplay(dt);\r\n}\r\n\r\nfunction parseTime(time) {\r\n    var s = time.split(\'\\:\');\r\n    return { h: parseInt(s[0]), m: parseInt(s[1]) };\r\n}' WHERE id_text_application=5;
UPDATE text_applications SET code='var pkg = com.sh.multitone.server.spectralink.textservice;\nimportPackage(pkg);\ndefineClass(Menu);\ndefineClass(MenuQuery);\ndefineClass(ItemAction);\ndefineClass(ActionItem);\ndefineClass(DisplayText);\nvar util = com.sh.multitone.server.util;\nimportPackage(util);\n\nvar events = HTM.getCancelableEvents(TS.from);		\nLOG.debug(\"{}:{} cancelable events\", TS.from, events.size());\nif (events.size() === 0) {\n	var dt = TS.getFinalMessage(\"Não foi encontrado nenhum evento que possa ter seu aceite cancelado para este ramal\");\n	TS.sendDisplay(dt);\n} else {\n    var mqo = {\n        query: function(menu) {\n            for (var i = 0; i < events.size(); i++) {\n                var e = events.get(i);\n    			var text;\n    			if (e.getUser() instanceof com.sh.multitone.server.daemons.EventsDaemon.EventItem) {\n    				var ei = e.getUser();\n    				text = ei.getEventType().getEventType();\n    			} else if (e.getUser() instanceof com.sh.multitone.server.daemons.TransportsDaemon.Transport) {\n    				var t = e.getUser();\n    				text = t.getTransportRequest().getPatientName();\n    				if (text.length() < 3) { // java.lang.String\n    				    LOG.debug(\"before: {}\", typeof text);\n    				    text = \"Nome: \" + text;\n    				    LOG.debug(\"after: {}\", typeof text);\n    				}\n    			} else {\n    				continue;\n    			}\n    			var iao = {\n    			    execute: function(menu, item) {\n    					var dt;							\n    					if (item.data instanceof com.sh.multitone.server.daemons.EventsDaemon.EventItem) {\n    						var ei = e.getUser();\n    						var eventType = ei.getEventType();\n    						var bed = ei.getBed();\n    						var text = \"Cancelar aceite de: \" + eventType.getEventType() + \" \" + \n    										\"Localidade: \" + Tools.getDefaultLocation(bed) + \" às \" + \n    										new Date(parseInt(ei.getT0())).toLocaleTimeString();\n    						dt = new DisplayText(menu, text);\n    					} else if (item.data instanceof com.sh.multitone.server.daemons.TransportsDaemon.Transport) {\n    						var t = e.getUser();\n    						var bed = t.getBed1();\n    						var text = \"Nº\" + t.getTransportRequest().getPatientId() + \" \" +\n    								t.getTransportRequest().getPatientName() + \" Para: \" +    \n    										Tools.getDefaultLocation(bed) + \" (\" + \n    										new Date(parseInt(t.getT0())).toLocaleTimeString() + \")\";\n    						dt = new DisplayText(menu, text);\n    					} else {\n    						return;\n    					}\n    					\n    					var iao0 = {\n    					    execute: function(menu, item) {\n    							var dt = TS.getFinalMessage(HTM.cancelAccept(e, TS.getFrom()));\n    							TS.sendDisplay(dt);\n    					    }\n    					}\n    					var ia0 = new JavaAdapter(pkg.ItemAction, iao0);\n    					dt.setAction(\"ok\", ia0);\n    					\n    					var iao1 = {\n    					    execute: function(menu, item) {\n    					        TS.sendMenu(menu);\n    					    }\n    					}\n    					var ia1 = new JavaAdapter(pkg.ItemAction, iao1);\n    					dt.setAction(\"left\",  ia1);\n    					TS.sendDisplay(dt);\n    			    }\n    			}\n    			var ia = new JavaAdapter(pkg.ItemAction, iao);\n    			var item = new ActionItem(text, e.getUser(), ia);\n    			menu.addItem(item);\n    		}\n        }\n    }\n    var mq = new JavaAdapter(pkg.MenuQuery, mqo);\n    var menu = new Menu(TS, null, mq);\n    menu.doQuery();\n    TS.sendMenu(menu);			\n}\n\n' WHERE id_text_application=6;
UPDATE text_applications SET code='var pkgts = com.sh.multitone.server.spectralink.textservice;\nimportPackage(pkgts);\ndefineClass(Menu);\ndefineClass(MenuQuery);\ndefineClass(ItemAction);\ndefineClass(ActionItem);\ndefineClass(DisplayText);\ndefineClass(Prompt);\nvar pkgutil = com.sh.multitone.server.util;\nimportPackage(pkgutil);\n\nvar remarks = null;\ntry {\n    if (ARGS != null) {\n        if (ARGS.hasOwnProperty(\"remarks\") && Array.isArray(ARGS.remarks)) {\n            remarks = ARGS.remarks;\n        }\n    }\n} catch (e) {\n    LOG.debug(e);\n}\n\nvar e = HTM.getCurrentEvent(TS.from);\nif (e === null) {\n	var dt = TS.getFinalMessage(\"Não há evento associado a esse ramal\");\n	TS.sendDisplay(dt);\n} else {\n    if (e.getUser() instanceof com.sh.multitone.server.daemons.EventsDaemon.EventItem) {\n		var ei = e.getUser();\n		var promptText = ei.getEventType().getEventType() + \" \" + Tools.getDefaultLocation(ei.getBed());\n		var eventId = ei.getIdEvent();\n		runApp(promptText, eventId, false);		\n	} else if (e.getUser() instanceof com.sh.multitone.server.daemons.TransportsDaemon.Transport) {\n		var t = e.getUser();\n		var transportId = t.getIdEvent();\n		var promptText = \"Nº\" + t.getTransportRequest().getPatientId() + \" \" +\n    							t.getTransportRequest().getPatientName() + \" \" +\n    							\"Para: \" +  Tools.getDefaultLocation(t.getBed1());\n		runApp(promptText, transportId, true);\n	} else {\n    	var dt = TS.getFinalMessage(\"Tipo de tarefa desconhecido\");\n    	TS.sendDisplay(dt);\n	}\n}\n\nfunction runApp(promptText, id, transport) {\n	if (remarks == null) {\n		sendPrompt(promptText, id, transport);\n	} else {\n		var mqo = {\n			query: function(menu) {\n				remarks.forEach(function(remark) {\n					var iao = {\n						execute: function(menu, item) {\n							if (item.text == \"[Outro]\") {\n								sendPrompt(promptText, id, transport);\n							} else {\n								writeRemarks(id, item.text, transport);\n							}\n						}\n					}\n					var ia = new JavaAdapter(pkgts.ItemAction, iao);\n					var item = new ActionItem(remark, null, ia);\n					menu.addItem(item);\n				});\n			}\n		}\n		var mq = new JavaAdapter(pkgts.MenuQuery, mqo);\n		var menu = new Menu(TS, null, mq);\n		menu.doQuery();\n		TS.sendMenu(menu);\n	}\n}\n\nfunction sendPrompt(promptText, id, transport) {\n    var po = {\n        text: function(text) {\n    		writeRemarks(id, text, transport);\n        }\n    }\n    var prompt = new JavaAdapter(pkgts.Prompt, po);\n    prompt.prompt = \"Observações para [\" + promptText + \"]\";\n    prompt.mode = \"alfa\";\n    LOG.debug(\"prompt: {}\", prompt.prompt);\n    TS.sendPrompt(prompt);\n}\n\nfunction writeRemarks(id, text, transport) {\n	LOG.info(\"[{}] REMARKS: [{}:{}:{}]\", TS.from, text, id, transport);\n    var msg = updateRemarks(id, text, transport) ? \"Observações atualizadas com sucesso\" : \"Erro ao atualizar as observações\";\n    var dt = TS.getFinalMessage(msg);\n    TS.sendDisplay(dt);\n}\n\nfunction updateRemarks(id, text, transport) {\n	var con = null;\n	var ps = null;\n	try {\n		con = Tools.getCon();\n		if (transport) {\n			ps = con.prepareStatement(\"UPDATE transports SET remarks=? WHERE id_transport=?\");\n		} else {\n			ps = con.prepareStatement(\"UPDATE events SET remarks=? WHERE id_event=?\");\n		}\n		ps.setString(1, text);\n		ps.setInt(2, id);\n		LOG.debug(Tools.stripObject(ps));\n		ps.executeUpdate();\n		return true;\n	} catch (e) {\n		LOG.error(e);\n		return false;\n	} finally {\n		DbUtils.closeQuietly(con, ps, null);\n	}\n}\n\n' WHERE id_text_application=7;
UPDATE text_applications SET code='var pkgts = com.sh.multitone.server.spectralink.textservice;\nimportPackage(pkgts);\ndefineClass(Menu);\ndefineClass(MenuQuery);\ndefineClass(ItemAction);\ndefineClass(ActionItem);\ndefineClass(DisplayText);\ndefineClass(Prompt);\nvar pkgutil = com.sh.multitone.server.util;\nimportPackage(pkgutil);\n\n\nvar remarks = null;\ntry {\n    if (ARGS != null) {\n        if (ARGS.hasOwnProperty(\"remarks\") && Array.isArray(ARGS.remarks)) {\n            remarks = ARGS.remarks;\n        }\n    }\n} catch (e) {\n    LOG.debug(e);\n}\n\nvar e = HTM.getCurrentEvent(TS.from);\nif (e === null) {\n	var dt = TS.getFinalMessage(\"Não há evento associado a esse ramal\");\n	TS.sendDisplay(dt);\n} else {\n    if (e.getUser() instanceof com.sh.multitone.server.daemons.EventsDaemon.EventItem) {\n		var ei = e.getUser();\n		var promptText = ei.getEventType().getEventType() + \" \" + Tools.getDefaultLocation(ei.getBed());\n		var eventId = ei.getIdEvent();\n		runApp(promptText, eventId, false);		\n	} else if (e.getUser() instanceof com.sh.multitone.server.daemons.TransportsDaemon.Transport) {\n		var t = e.getUser();\n		var transportId = t.getIdEvent();\n		var promptText = \"Nº\" + t.getTransportRequest().getPatientId() + \" \" +\n    							t.getTransportRequest().getPatientName() + \" \" +\n    							\"Para: \" +  Tools.getDefaultLocation(t.getBed1());\n		runApp(promptText, transportId, true);\n	} else {\n    	var dt = TS.getFinalMessage(\"Tipo de tarefa desconhecido\");\n    	TS.sendDisplay(dt);\n	}\n}\n\nfunction runApp(promptText, id, transport) {\n	if (remarks == null) {\n		sendPrompt(promptText, id, transport);\n	} else {\n		var mqo = {\n			query: function(menu) {\n				remarks.forEach(function(remark) {\n					var iao = {\n						execute: function(menu, item) {\n							if (item.text == \"[Outro]\") {\n								sendPrompt(promptText, id, transport);\n							} else {\n								writeRemarks(id, item.text, transport);\n							}\n						}\n					}\n					var ia = new JavaAdapter(pkgts.ItemAction, iao);\n					var item = new ActionItem(remark, null, ia);\n					menu.addItem(item);\n				});\n			}\n		}\n		var mq = new JavaAdapter(pkgts.MenuQuery, mqo);\n		var menu = new Menu(TS, null, mq);\n		menu.doQuery();\n		TS.sendMenu(menu);\n	}\n}\n\nfunction sendPrompt(promptText, id, transport) {\n    var po = {\n        text: function(text) {\n    		writeRemarks(id, text, transport);\n        }\n    }\n    var prompt = new JavaAdapter(pkgts.Prompt, po);\n    prompt.prompt = \"Observações para [\" + promptText + \"]\";\n    prompt.mode = \"alfa\";\n    LOG.debug(\"prompt: {}\", prompt.prompt);\n    TS.sendPrompt(prompt);\n}\n\nfunction writeRemarks(id, text, transport) {\n	LOG.info(\"[{}] REMARKS: [{}:{}:{}]\", TS.from, text, id, transport);\n	var msg;\n	if (transport == false) {\n	     msg = \"Cancelamento de evento via MSF não implementado no momento\";\n	} else {\n	    var result = TRANSPORT.handsetCancelTransport(id, TS.from, text);\n	    msg = result ? \"Cancelamento de transporte realizado com sucesso\" : \"Erro ao cancelar transporte\";\n	}\n    var dt = TS.getFinalMessage(msg);\n    TS.sendDisplay(dt);\n}\n\nfunction updateRemarks(id, text, transport) {\n	var con = null;\n	var ps = null;\n	try {\n		con = Tools.getCon();\n		if (transport) {\n			ps = con.prepareStatement(\"UPDATE transports SET remarks=? WHERE id_transport=?\");\n		} else {\n			ps = con.prepareStatement(\"UPDATE events SET remarks=? WHERE id_event=?\");\n		}\n		ps.setString(1, text);\n		ps.setInt(2, id);\n		LOG.debug(Tools.stripObject(ps));\n		ps.executeUpdate();\n		return true;\n	} catch (e) {\n		LOG.error(e);\n		return false;\n	} finally {\n		DbUtils.closeQuietly(con, ps, null);\n	}\n}\n\n' WHERE id_text_application=8;

# -- Triggers calling functions calling GROUP_CONCAT into a variable with 1KB (data too long for field):
DROP TRIGGER IF EXISTS msf_log_after_insert;
DROP TRIGGER IF EXISTS msf_log_after_update;
DROP TRIGGER IF EXISTS attendance_after_insert;
DROP TRIGGER IF EXISTS attendance_after_update;

# -- Task timer
ALTER TABLE `tasks` 
ADD COLUMN `timer` INT NOT NULL DEFAULT 0 AFTER `script_map`;

# -- CC v
CREATE TABLE `surgery_map_states` (
  `id_surgery_map_state` int(11) NOT NULL AUTO_INCREMENT,
  `surgery_map_state` varchar(45) NOT NULL,
  PRIMARY KEY (`id_surgery_map_state`),
  UNIQUE KEY `UNIQUE` (`surgery_map_state`)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;

INSERT INTO surgery_map_states (id_surgery_map_state, surgery_map_state) VALUES
(1, "Em alteração"),
(2, "Pronto"),
(3, "Executando"),
(4, "Executado");

CREATE TABLE `surgery_maps` (
  `id_surgery_map` int(11) NOT NULL AUTO_INCREMENT,
  `map_date` bigint(20) NOT NULL,
  `id_surgery_map_state` int(11) NOT NULL,
  `id_user` int(11) DEFAULT NULL,
  `map_updated` bigint(20) NOT NULL,
  `map_synched` bigint(20) DEFAULT NULL,
  PRIMARY KEY (`id_surgery_map`),
  UNIQUE KEY `unique` (`map_date`),
  KEY `fk_surgery_map_1_idx` (`id_surgery_map_state`),
  KEY `fk_surgery_map_2_idx` (`id_user`),
  CONSTRAINT `fk_surgery_map_1` FOREIGN KEY (`id_surgery_map_state`) REFERENCES `surgery_map_states` (`id_surgery_map_state`) ON UPDATE CASCADE,
  CONSTRAINT `fk_surgery_map_2` FOREIGN KEY (`id_user`) REFERENCES `users` (`id_user`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;

CREATE TABLE `surgery_states` (
  `id_surgery_state` int(11) NOT NULL AUTO_INCREMENT,
  `surgery_state` varchar(45) NOT NULL,
  PRIMARY KEY (`id_surgery_state`),
  UNIQUE KEY `UNIQUE` (`surgery_state`)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;

INSERT INTO surgery_states (id_surgery_state, surgery_state) VALUES
(1, "Pendente de marcação"),
(2, "Sala marcada"),
(3, "Realizada"),
(4, "Transferida"),
(5, "Cancelada");

CREATE TABLE `surgeries` (
  `id_surgery` int(11) NOT NULL AUTO_INCREMENT,
  `id_surgery_map` int(11) NOT NULL,
  `id_mv` int(11) NOT NULL,
  `id_bed` int(11) DEFAULT NULL,
  `id_surgery_state` int(11) NOT NULL,
  `schedule_start` bigint(20) NOT NULL,
  `schedule_end` bigint(20) NOT NULL,
  `setup_start` bigint(20) NOT NULL,
  `setup_end` bigint(20) NOT NULL,
  `current_start` bigint(20) NOT NULL,
  `current_end` bigint(20) NOT NULL,
  `patient` varchar(255) NOT NULL,
  `id_mv_surgeon` int(11) NOT NULL,
  `surgeon` varchar(255) NOT NULL,
  `id_mv_surgery` int(11) NOT NULL,
  `surgery` varchar(255) NOT NULL,
  `remarks` varchar(1024) DEFAULT NULL,
  `report` text NOT NULL,
  PRIMARY KEY (`id_surgery`),
  UNIQUE KEY `unique` (`id_surgery_map`,`id_mv`),
  KEY `fk_surgeries_2_idx` (`id_bed`),
  KEY `fk_surgeries_3_idx` (`id_surgery_state`),
  CONSTRAINT `fk_surgeries_1` FOREIGN KEY (`id_surgery_map`) REFERENCES `surgery_maps` (`id_surgery_map`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_surgeries_2` FOREIGN KEY (`id_bed`) REFERENCES `beds` (`id_bed`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_surgeries_3` FOREIGN KEY (`id_surgery_state`) REFERENCES `surgery_states` (`id_surgery_state`) ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;

CREATE TABLE `surgery_tags` (
  `id_surgery_tag` int(11) NOT NULL AUTO_INCREMENT,
  `surgery_tag` varchar(45) NOT NULL,
  `description` varchar(255) NOT NULL,
  PRIMARY KEY (`id_surgery_tag`)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;

INSERT INTO `surgery_tags` (`id_surgery_tag`, `surgery_tag`, `description`) VALUES ('1', 'PÓS', 'Pós Cirúrgico');
INSERT INTO `surgery_tags` (`id_surgery_tag`, `surgery_tag`, `description`) VALUES ('2', 'AUT', 'Autorizado');
INSERT INTO `surgery_tags` (`id_surgery_tag`, `surgery_tag`, `description`) VALUES ('3', 'S/MAT', 'Autorizado sem material');
INSERT INTO `surgery_tags` (`id_surgery_tag`, `surgery_tag`, `description`) VALUES ('4', 'LISTA', 'Relação de materiais especiais');
INSERT INTO `surgery_tags` (`id_surgery_tag`, `surgery_tag`, `description`) VALUES ('5', 'UTI', 'Paciente está na UTI');
INSERT INTO `surgery_tags` (`id_surgery_tag`, `surgery_tag`, `description`) VALUES ('6', 'UTI', 'Reserva de UTI');
INSERT INTO `surgery_tags` (`id_surgery_tag`, `surgery_tag`, `description`) VALUES ('7', 'SG', 'Reserva de Sangue');
INSERT INTO `surgery_tags` (`id_surgery_tag`, `surgery_tag`, `description`) VALUES ('8', 'XI', 'Reserva do robô');
INSERT INTO `surgery_tags` (`id_surgery_tag`, `surgery_tag`, `description`) VALUES ('9', 'SI', 'Reserva do robô');
INSERT INTO `surgery_tags` (`id_surgery_tag`, `surgery_tag`, `description`) VALUES ('10', 'LÁTEX', 'Paciente alérgico a látex');
INSERT INTO `surgery_tags` (`id_surgery_tag`, `surgery_tag`, `description`) VALUES ('11', '&#9993;', 'Autorizado o pacote');
INSERT INTO `surgery_tags` (`id_surgery_tag`, `surgery_tag`, `description`) VALUES ('12', 'PART', 'Particular');
INSERT INTO `surgery_tags` (`id_surgery_tag`, `surgery_tag`, `description`) VALUES ('13', '2EQU', '2 equipes');
INSERT INTO `surgery_tags` (`id_surgery_tag`, `surgery_tag`, `description`) VALUES ('14', 'N/C', 'Nada consta');
INSERT INTO `surgery_tags` (`id_surgery_tag`, `surgery_tag`, `description`) VALUES ('15', 'ISOL', 'Isolamento');
INSERT INTO `surgery_tags` (`id_surgery_tag`, `surgery_tag`, `description`) VALUES ('16', 'CONT', 'Precaução de contato');
INSERT INTO `surgery_tags` (`id_surgery_tag`, `surgery_tag`, `description`) VALUES ('17', 'GOT', 'Precaução de gotícula');
INSERT INTO `surgery_tags` (`id_surgery_tag`, `surgery_tag`, `description`) VALUES ('18', 'HOMÔ', 'Homônimo');
INSERT INTO `surgery_tags` (`id_surgery_tag`, `surgery_tag`, `description`) VALUES ('19', 'CONG', 'Congelação');
INSERT INTO `surgery_tags` (`surgery_tag`, `description`) VALUES ('COLAB', 'Colaborador');
INSERT INTO `surgery_tags` (`surgery_tag`, `description`) VALUES ('TV', 'Escopia');
INSERT INTO `surgery_tags` (`surgery_tag`, `description`) VALUES ('USG', 'Ultrassonografia');
INSERT INTO `surgery_tags` (`surgery_tag`, `description`) VALUES ('ANLSE', 'Em análise');
INSERT INTO `surgery_tags` (`surgery_tag`, `description`) VALUES ('PED', 'Pediatria');
INSERT INTO `surgery_tags` (`surgery_tag`, `description`) VALUES ('JUS', 'Justificar');

CREATE TABLE `surgery_surgery_tags` (
  `id_surgery_surgery_tag` int(11) NOT NULL AUTO_INCREMENT,
  `id_surgery` int(11) NOT NULL,
  `id_surgery_tag` int(11) NOT NULL,
  PRIMARY KEY (`id_surgery_surgery_tag`),
  UNIQUE KEY `id_surgery_tag` (`id_surgery_tag`,`id_surgery`),
  KEY `fk_surgery_surgery_tags_1_idx` (`id_surgery`),
  CONSTRAINT `fk_surgery_surgery_tags_1` FOREIGN KEY (`id_surgery`) REFERENCES `surgeries` (`id_surgery`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_surgery_surgery_tags_2` FOREIGN KEY (`id_surgery_tag`) REFERENCES `surgery_tags` (`id_surgery_tag`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;

CREATE TABLE `surgery_steps` (
  `id_surgery_step` int(11) NOT NULL AUTO_INCREMENT,
  `surgery_step` varchar(45) NOT NULL,
  PRIMARY KEY (`id_surgery_step`),
  UNIQUE KEY `UNIQUE` (`surgery_step`)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;

INSERT INTO surgery_steps (id_surgery_step, surgery_step) VALUES
(1,'Checagem paciente'),
(2,'Solicitação de transporte'),
(3,'Paciente na sala'),
(4,'Anestesista na sala'),
(5,'Médico na Sala'),
(6,'Início de anestesia'),
(7,'Timeout'),
(8,'Início de cirurgia'),
(9,'Fim de cirurgia'),
(10,'Fim de anestesia'),
(11,'Saída paciente'),
(12,'Preparo da sala'),
(13,'Limpeza'),
(14,'Farmácia'),
(15,'Sala pronta');

CREATE TABLE `surgery_surgery_steps` (
  `id_surgery_surgery_step` int(11) NOT NULL AUTO_INCREMENT,
  `id_surgery` int(11) NOT NULL,
  `id_surgery_step` int(11) NOT NULL,
  `date_executed` bigint(20) DEFAULT NULL,
  `id_event_source` int(11) DEFAULT NULL,
  `event_data` varchar(45) DEFAULT NULL,
  PRIMARY KEY (`id_surgery_surgery_step`),
  UNIQUE KEY `UNIQUE` (`id_surgery`,`id_surgery_step`),
  KEY `fk_surgery_surgery_steps_1_idx` (`id_surgery`),
  KEY `fk_surgery_surgery_steps_2_idx` (`id_surgery_step`),
  KEY `fk_surgery_surgery_steps_3_idx` (`id_event_source`),
  CONSTRAINT `fk_surgery_surgery_steps_1` FOREIGN KEY (`id_surgery`) REFERENCES `surgeries` (`id_surgery`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_surgery_surgery_steps_2` FOREIGN KEY (`id_surgery_step`) REFERENCES `surgery_steps` (`id_surgery_step`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_surgery_surgery_steps_3` FOREIGN KEY (`id_event_source`) REFERENCES `event_sources` (`id_event_source`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;

DELIMITER $$
CREATE TRIGGER addSurgerySteps AFTER INSERT ON surgeries
FOR EACH ROW
BEGIN
	INSERT INTO surgery_surgery_steps(id_surgery, id_surgery_step)
	SELECT NEW.id_surgery, id_surgery_step FROM surgery_steps ORDER BY id_surgery_step;
END$$
DELIMITER ;

CREATE TABLE `surgical_centers` (
  `id_surgical_center` int(11) NOT NULL AUTO_INCREMENT,
  `surgical_center` varchar(45) NOT NULL,
  PRIMARY KEY (`id_surgical_center`),
  UNIQUE KEY `surgical_center_UNIQUE` (`surgical_center`)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;

INSERT INTO surgical_centers (id_surgical_center, surgical_center) VALUES (1, 'CC');

ALTER TABLE `beds` 
ADD COLUMN `id_surgical_center` INT NULL AFTER `transport_max_time`,
ADD INDEX `fk_beds_2_idx` (`id_surgical_center` ASC);
ALTER TABLE `beds` 
ADD CONSTRAINT `fk_beds_2`
  FOREIGN KEY (`id_surgical_center`)
  REFERENCES `surgical_centers` (`id_surgical_center`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;

DELIMITER $$
CREATE FUNCTION `GETISODATETIME`(timeInMilliseconds BIGINT) RETURNS varchar(20) CHARSET latin1
BEGIN
IF timeInMilliseconds IS NULL THEN 
		RETURN '0';
	ELSE
		RETURN DATE_FORMAT(FROM_UNIXTIME(timeInMilliseconds/1000 DIV 1), '%Y-%m-%dT%T');
	END IF;
RETURN 1;
END$$
DELIMITER ;

CREATE TABLE `surgery_notification_types` (
  `id_surgery_notification_type` int(11) NOT NULL AUTO_INCREMENT,
  `surgery_notification_type` varchar(45) NOT NULL,
  PRIMARY KEY (`id_surgery_notification_type`),
  UNIQUE KEY `surgery_notification_type_UNIQUE` (`surgery_notification_type`)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;

INSERT INTO surgery_notification_types (id_surgery_notification_type, surgery_notification_type)
VALUES
(1, "Verificação de paciente"),
(2, "Solicitação de transporte"),
(3, "Nova cirurgia encontrada"),
(4, "Cirurgia fora do prazo"),
(5, "Cirurgia fora do prazo (crítico)"),
(6, "Cirurgia comprometida"),
(7, "Ação do fluxo de trabalho inválida"),
(8, "Retrocesso no fluxo de trabalho"),
(9, "Cirurgia finalizada antecipadamente"),
(10, "Mapa de cirurgias em manutenção"),
(11, "Mapa de cirurgias reconfigurado"),
(12, "Cirurgia removida");

CREATE TABLE `surgery_notifications` (
  `id_surgery_notification` int(11) NOT NULL AUTO_INCREMENT,
  `id_surgery` int(11) DEFAULT NULL,
  `id_surgery_notification_type` int(11) NOT NULL,
  `date_created` bigint(20) NOT NULL,
  PRIMARY KEY (`id_surgery_notification`),
  KEY `fk_surgery_notifications_1_idx` (`id_surgery`),
  KEY `fk_surgery_notifications_2_idx` (`id_surgery_notification_type`),
  CONSTRAINT `fk_surgery_notifications_1` FOREIGN KEY (`id_surgery`) REFERENCES `surgeries` (`id_surgery`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_surgery_notifications_2` FOREIGN KEY (`id_surgery_notification_type`) REFERENCES `surgery_notification_types` (`id_surgery_notification_type`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;

DROP VIEW view_beds;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_beds` AS select `c`.`id_building` AS `id_building`,`c`.`building` AS `building`,`c`.`id_wing` AS `id_wing`,`c`.`wing` AS `wing`,`a`.`id_room` AS `id_room`,`b`.`room` AS `room`,`b`.`beds` AS `beds`,`a`.`id_bed` AS `id_bed`,`a`.`bed` AS `bed`,`a`.`id_sector` AS `id_sector`,`d`.`sector` AS `sector`,`c`.`r4` AS `r4_wing`,`c`.`r5_ext` AS `r5_ext_wing`,`b`.`r4` AS `r4_room`,`b`.`r5_ext` AS `r5_ext_room`,`a`.`r4` AS `r4`,`a`.`r5_ext` AS `r5_ext`,`a`.`id_mv_bed` AS `id_mv_bed`,`a`.`extension` AS `extension`,`a`.`hl7` AS `hl7`,`a`.`smart_hospitality` AS `smart_hospitality`,`a`.`id_reader` AS `id_reader`,`a`.`id_surgical_center` AS `id_surgical_center`,`a`.`transport_max_time` AS `transport_max_time`,`e`.`patient_name` AS `patient_name`,date_format(`e`.`birth_date`,'%d/%m/%Y') AS `birth_date`,`e`.`id_service` AS `id_service`,`e`.`id_mv` AS `id_mv`,`e`.`operations` AS `operations`,`e`.`state` AS `state`,`e`.`c_state` AS `c_state`,`e`.`last_id_mv` AS `last_id_mv`,`e`.`last_operations` AS `last_operations`,`e`.`last_state` AS `last_state`,`e`.`last_c_state` AS `last_c_state`,(select group_concat(concat(`e`.`event_type`,':',`t`.`task`) order by `e`.`event_type` ASC separator ',') from ((`bed_event_tasks` `x` left join `event_types` `e` on((`e`.`id_event_type` = `x`.`id_event_type`))) left join `tasks` `t` on((`t`.`id_task` = `x`.`id_task`))) where (`x`.`id_bed` = `a`.`id_bed`) group by `x`.`id_bed`) AS `event_tasks`,(select concat('{',group_concat(concat('"',`e`.`id_event_type`,'":',`t`.`id_task`) order by `e`.`id_event_type` ASC separator ','),'}') from ((`bed_event_tasks` `x` left join `event_types` `e` on((`e`.`id_event_type` = `x`.`id_event_type`))) left join `tasks` `t` on((`t`.`id_task` = `x`.`id_task`))) where (`x`.`id_bed` = `a`.`id_bed`) group by `x`.`id_bed`) AS `event_tasks_json` from ((((`beds` `a` join `view_rooms` `b` on((`a`.`id_room` = `b`.`id_room`))) join `view_wings` `c` on((`b`.`id_wing` = `c`.`id_wing`))) left join `sectors` `d` on((`a`.`id_sector` = `d`.`id_sector`))) left join `services` `e` on((`a`.`id_service` = `e`.`id_service`)));
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_surgeries` AS select `b`.`map_date` AS `map_date`,`a`.`id_surgery` AS `id_surgery`,`a`.`id_surgery_map` AS `id_surgery_map`,`a`.`id_mv` AS `id_mv`,`a`.`id_bed` AS `id_bed`,`a`.`id_surgery_state` AS `id_surgery_state`,`a`.`schedule_start` AS `schedule_start`,`a`.`schedule_end` AS `schedule_end`,`a`.`setup_start` AS `setup_start`,`a`.`setup_end` AS `setup_end`,`a`.`current_start` AS `current_start`,`a`.`current_end` AS `current_end`,`a`.`patient` AS `patient`,`a`.`id_mv_surgeon` AS `id_mv_surgeon`,`a`.`surgeon` AS `surgeon`,`a`.`id_mv_surgery` AS `id_mv_surgery`,`a`.`surgery` AS `surgery`,`a`.`remarks` AS `remarks`,`a`.`report` AS `report`,`GETISODATETIME`(`a`.`schedule_start`) AS `schedule0`,`GETISODATETIME`(`a`.`schedule_end`) AS `schedule1`,`GETISODATETIME`(`a`.`setup_start`) AS `setup0`,`GETISODATETIME`(`a`.`setup_end`) AS `setup1`,`GETISODATETIME`(`a`.`current_start`) AS `current0`,`GETISODATETIME`(`a`.`current_end`) AS `current1`,group_concat(`c`.`id_surgery_tag` order by `c`.`surgery_tag` ASC separator ',') AS `tags`,group_concat(concat(`d`.`id_surgery_step`,'	',`d`.`id_event_source`,'	',convert(`d`.`event_data` using utf8),'	',convert(`GETISODATETIME`(`d`.`date_executed`) using utf8)) order by `d`.`id_surgery_step` ASC separator ',') AS `steps` from (((`surgeries` `a` join `surgery_maps` `b` on((`a`.`id_surgery_map` = `b`.`id_surgery_map`))) left join (select `x`.`id_surgery` AS `id_surgery`,`x`.`id_surgery_tag` AS `id_surgery_tag`,`y`.`surgery_tag` AS `surgery_tag` from (`surgery_surgery_tags` `x` join `surgery_tags` `y` on((`x`.`id_surgery_tag` = `y`.`id_surgery_tag`)))) `c` on((`a`.`id_surgery` = `c`.`id_surgery`))) left join `surgery_surgery_steps` `d` on((`a`.`id_surgery` = `d`.`id_surgery`))) group by `a`.`id_surgery`;

# -- 24/7
ALTER TABLE `surgeries` 
ADD COLUMN `id_original_surgery_map` INT NULL AFTER `id_surgery_map`,
ADD INDEX `fk_surgeries_4_idx` (`id_original_surgery_map` ASC);
ALTER TABLE `surgeries` 
ADD CONSTRAINT `fk_surgeries_4`
  FOREIGN KEY (`id_original_surgery_map`)
  REFERENCES `surgery_maps` (`id_surgery_map`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;
DROP VIEW view_surgeries;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_surgeries` AS select `b`.`map_date` AS `map_date`,`a`.`id_surgery` AS `id_surgery`,`a`.`id_surgery_map` AS `id_surgery_map`,`a`.`id_original_surgery_map` AS `id_original_surgery_map`,`a`.`id_mv` AS `id_mv`,`a`.`id_bed` AS `id_bed`,`a`.`id_surgery_state` AS `id_surgery_state`,`a`.`schedule_start` AS `schedule_start`,`a`.`schedule_end` AS `schedule_end`,`a`.`setup_start` AS `setup_start`,`a`.`setup_end` AS `setup_end`,`a`.`current_start` AS `current_start`,`a`.`current_end` AS `current_end`,`a`.`patient` AS `patient`,`a`.`id_mv_surgeon` AS `id_mv_surgeon`,`a`.`surgeon` AS `surgeon`,`a`.`id_mv_surgery` AS `id_mv_surgery`,`a`.`surgery` AS `surgery`,`a`.`remarks` AS `remarks`,`a`.`report` AS `report`,`GETISODATETIME`(`a`.`schedule_start`) AS `schedule0`,`GETISODATETIME`(`a`.`schedule_end`) AS `schedule1`,`GETISODATETIME`(`a`.`setup_start`) AS `setup0`,`GETISODATETIME`(`a`.`setup_end`) AS `setup1`,`GETISODATETIME`(`a`.`current_start`) AS `current0`,`GETISODATETIME`(`a`.`current_end`) AS `current1`,group_concat(distinct `c`.`id_surgery_tag` order by `c`.`surgery_tag` ASC separator ',') AS `tags`,group_concat(concat(`d`.`id_surgery_step`,'	',ifnull(`d`.`id_event_source`,'-1'),'	',ifnull(convert(`d`.`event_data` using utf8),''),'	',ifnull(convert(`GETISODATETIME`(`d`.`date_executed`) using utf8),'')) order by `d`.`id_surgery_step` ASC separator ',') AS `steps` from (((`surgeries` `a` join `surgery_maps` `b` on((`a`.`id_surgery_map` = `b`.`id_surgery_map`))) left join (select `x`.`id_surgery` AS `id_surgery`,`x`.`id_surgery_tag` AS `id_surgery_tag`,`y`.`surgery_tag` AS `surgery_tag` from (`surgery_surgery_tags` `x` join `surgery_tags` `y` on((`x`.`id_surgery_tag` = `y`.`id_surgery_tag`)))) `c` on((`a`.`id_surgery` = `c`.`id_surgery`))) left join `surgery_surgery_steps` `d` on((`a`.`id_surgery` = `d`.`id_surgery`))) group by `a`.`id_surgery`;

# -- COORDENADOR
ALTER TABLE surgery_maps
ADD COLUMN coordinator VARCHAR(255) NULL;
DROP VIEW IF EXISTS view_surgery_maps;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_surgery_maps` AS select `surgery_maps`.`id_surgery_map` AS `id_surgery_map`,`surgery_maps`.`map_date` AS `map_date`,`surgery_maps`.`id_surgery_map_state` AS `id_surgery_map_state`,`surgery_maps`.`id_user` AS `id_user`,`surgery_maps`.`map_updated` AS `map_updated`,`surgery_maps`.`map_synched` AS `map_synched`,`surgery_maps`.`coordinator` AS `coordinator`,`GETISODATETIME`(`surgery_maps`.`map_date`) AS `map_date_str` from `surgery_maps`;

# -- CC ^

# -- CORREÇÃO RELATÓRIOS DE TRANSPORTE
DROP VIEW view_staff_members;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_staff_members` AS select `a`.`id_staff_member` AS `id_staff_member`,`a`.`staff_member` AS `staff_member`,`a`.`registration` AS `registration`,`a`.`pager` AS `pager`,`a`.`card` AS `card`,`a`.`remarks` AS `remarks`,`a`.`last_task` AS `last_task`,`a`.`login_data` AS `login_data`,`a`.`data_label` AS `data_label`,`a`.`timeouts` AS `timeouts`,`a`.`rejections` AS `rejections`,`a`.`calls` AS `calls`,`a`.`login_time` AS `login_time`,`a`.`pause_limit` AS `pause_limit`,if((sum(if((`c`.`id_staff_group_type` = 1),1,0)) > 0),1,0) AS `transport`,group_concat(`c`.`staff_group` order by `c`.`staff_group` ASC separator ',') AS `groups`,group_concat(`c`.`id_staff_group` order by `c`.`id_staff_group` ASC separator ',') AS `id_groups` from ((`staff_members` `a` left join `staff_member_groups` `b` on((`a`.`id_staff_member` = `b`.`id_staff_member`))) left join `staff_groups` `c` on((`b`.`id_staff_group` = `c`.`id_staff_group`))) group by `a`.`id_staff_member` order by `a`.`staff_member`;

# -- SYS RESUME
ALTER TABLE `tap_log` 
ADD COLUMN `id_task` INT NULL AFTER `ttl`,
ADD COLUMN `pager_task` VARCHAR(45) NULL AFTER `id_task`,
ADD COLUMN `step` INT NULL AFTER `pager_task`,
ADD INDEX `fk_tap_log_2_idx` (`id_task` ASC),
ADD INDEX `index4` (`pager_task` ASC),
ADD INDEX `index5` (`step` ASC);
ALTER TABLE `tap_log` 
ADD CONSTRAINT `fk_tap_log_2`
  FOREIGN KEY (`id_task`)
  REFERENCES `tasks` (`id_task`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;

DROP VIEW view_tap_log;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_tap_log` AS select `a`.`id_tap_log` AS `id_tap_log`,`a`.`id_event` AS `id_event`,`a`.`message` AS `message`,`a`.`address` AS `address`,`a`.`start_time` AS `start_time`,`a`.`end_time` AS `end_time`,`a`.`response` AS `response`,`a`.`ttl` AS `ttl`,`a`.`id_task` AS `id_task`,`a`.`pager_task` AS `pager_task`,`a`.`step` AS `step`,date_format(from_unixtime((`a`.`start_time` / 1000)),'%d/%m/%Y %H:%i:%s') AS `start_date`,date_format(from_unixtime((`a`.`end_time` / 1000)),'%d/%m/%Y %H:%i:%s') AS `end_date`,(((`a`.`end_time` - `a`.`start_time`) / 1000) DIV 1) AS `total_time`,sec_to_time(floor(((`a`.`end_time` - `a`.`start_time`) / 1000))) AS `total`,`e`.`id_event_category` AS `id_event_category`,`e`.`event_category` AS `event_category`,`c`.`id_event_type` AS `id_event_type`,`c`.`event_type` AS `event_type`,`d`.`id_building` AS `id_building`,`d`.`building` AS `building`,`d`.`id_wing` AS `id_wing`,`d`.`wing` AS `wing`,`d`.`room` AS `room`,`d`.`bed` AS `bed` from ((((`tap_log` `a` join `events` `b` on((`a`.`id_event` = `b`.`id_event`))) join `event_types` `c` on((`b`.`id_event_type` = `c`.`id_event_type`))) join `view_beds` `d` on((`b`.`id_bed` = `d`.`id_bed`))) join `event_categories` `e` on((`c`.`id_event_category` = `e`.`id_event_category`)));

ALTER TABLE `transports` 
ADD COLUMN `id_staff_group` INT NULL AFTER `remarks`,
ADD COLUMN `min_members` INT NULL AFTER `id_staff_group`,
ADD COLUMN `staff_members` VARCHAR(255) NULL AFTER `min_members`,
ADD INDEX `fk_transports_10_idx` (`id_staff_group` ASC);
ALTER TABLE `transports` 
ADD CONSTRAINT `fk_transports_10`
  FOREIGN KEY (`id_staff_group`)
  REFERENCES `staff_groups` (`id_staff_group`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;

ALTER TABLE `events` 
ADD COLUMN `rauland_call` BIT NULL;

# -- FIX: MISSING RFID event_source;
INSERT IGNORE INTO `event_sources` (`id_event_source`, `event_source`) VALUES ('8', 'RFID');

# -- transport x surgeries
ALTER TABLE `transports` 
ADD COLUMN `id_surgery` INT NULL,
ADD INDEX `fk_transports_11_idx` (`id_surgery` ASC);
ALTER TABLE `transports` 
ADD CONSTRAINT `fk_transports_11`
  FOREIGN KEY (`id_surgery`)
  REFERENCES `surgeries` (`id_surgery`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;

DROP VIEW view_transports;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_transports` AS select `a`.`id_transport` AS `id_transport`,`a`.`id_patient` AS `id_patient`,`a`.`id_surgery` AS `id_surgery`,`a`.`patient_name` AS `patient_name`,`a`.`requester_name` AS `requester_name`,`b`.`transport_type` AS `transport_type`,`c`.`transport_reason` AS `transport_reason`,`a`.`id_transport_type` AS `id_transport_type`,`a`.`id_transport_reason` AS `id_transport_reason`,`a`.`t0` AS `t0`,`a`.`priority` AS `priority`,`a`.`biohazard` AS `biohazard`,`es0`.`event_source` AS `t0_event_source`,`a`.`t0_event_source` AS `id_t0_event_source`,`a`.`t0_event_data` AS `t0_event_data`,`a`.`t1` AS `t1`,`es1`.`event_source` AS `t1_event_source`,`a`.`t1_event_source` AS `id_t1_event_source`,`a`.`t1_event_data` AS `t1_event_data`,`a`.`t2` AS `t2`,`es2`.`event_source` AS `t2_event_source`,`a`.`t2_event_source` AS `id_t2_event_source`,`a`.`t2_event_data` AS `t2_event_data`,`a`.`t3` AS `t3`,`es3`.`event_source` AS `t3_event_source`,`a`.`t3_event_source` AS `id_t3_event_source`,`a`.`t3_event_data` AS `t3_event_data`,`a`.`t4` AS `t4`,`es4`.`event_source` AS `t4_event_source`,`a`.`t4_event_source` AS `id_t4_event_source`,`a`.`t4_event_data` AS `t4_event_data`,`a`.`cancel_reason` AS `cancel_reason`,`d`.`id_building` AS `id_building0`,`d`.`building` AS `building0`,`d`.`id_wing` AS `id_wing0`,`d`.`wing` AS `wing0`,`d`.`room` AS `room0`,`d`.`bed` AS `bed0`,`d`.`id_sector` AS `id_sector0`,`d`.`sector` AS `sector0`,`e`.`id_building` AS `id_building1`,`e`.`building` AS `building1`,`e`.`id_wing` AS `id_wing1`,`e`.`wing` AS `wing1`,`e`.`room` AS `room1`,`e`.`bed` AS `bed1`,`e`.`id_sector` AS `id_sector1`,`e`.`sector` AS `sector1`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`a`.`t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t1_date`,date_format(from_unixtime((`a`.`t2` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t2_date`,date_format(from_unixtime((`a`.`t3` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t3_date`,date_format(from_unixtime((`a`.`t4` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t4_date`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y') AS `t0_day`,date_format(from_unixtime((`a`.`t0` / 1000)),'%H:%i:%s') AS `t0_time`,if((date_format(from_unixtime((`a`.`t0` / 1000)),'%H:%i:%s') between '07:00:00' and '18:59:59'),0,1) AS `shift`,`a`.`allocation_time` AS `allocation_time`,`a`.`accept_time` AS `accept_time`,`a`.`response_time` AS `response_time`,`a`.`activity_time` AS `activity_time`,`a`.`total_time` AS `total_time`,concat('',sec_to_time(`a`.`allocation_time`)) AS `allocation`,concat('',sec_to_time(`a`.`accept_time`)) AS `accept`,concat('',sec_to_time(`a`.`response_time`)) AS `response`,concat('',sec_to_time(`a`.`activity_time`)) AS `activity`,concat('',sec_to_time(`a`.`total_time`)) AS `total`,`a`.`handsets` AS `handsets`,`a`.`handset_attendances` AS `handset_attendances`,`a`.`remarks` AS `remarks` from (((((((((`transports` `a` join `transport_types` `b` on((`a`.`id_transport_type` = `b`.`id_transport_type`))) join `transport_reasons` `c` on((`a`.`id_transport_reason` = `c`.`id_transport_reason`))) join `view_beds` `d` on((`a`.`id_bed0` = `d`.`id_bed`))) join `view_beds` `e` on((`a`.`id_bed1` = `e`.`id_bed`))) join `event_sources` `es0` on((`a`.`t0_event_source` = `es0`.`id_event_source`))) left join `event_sources` `es1` on((`a`.`t1_event_source` = `es1`.`id_event_source`))) left join `event_sources` `es2` on((`a`.`t2_event_source` = `es2`.`id_event_source`))) left join `event_sources` `es3` on((`a`.`t3_event_source` = `es3`.`id_event_source`))) left join `event_sources` `es4` on((`a`.`t4_event_source` = `es4`.`id_event_source`)));

# -- surgeries x transport
ALTER TABLE `surgeries` 
ADD COLUMN `id_transport` INT NULL AFTER `report`,
ADD INDEX `fk_surgeries_5_idx` (`id_transport` ASC);
ALTER TABLE `surgeries` 
ADD CONSTRAINT `fk_surgeries_5`
  FOREIGN KEY (`id_transport`)
  REFERENCES `transports` (`id_transport`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;

DROP VIEW view_surgeries;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_surgeries` AS select `b`.`map_date` AS `map_date`,`a`.`id_surgery` AS `id_surgery`,`a`.`id_surgery_map` AS `id_surgery_map`,`a`.`id_original_surgery_map` AS `id_original_surgery_map`,`a`.`id_mv` AS `id_mv`,`a`.`id_bed` AS `id_bed`,`a`.`id_surgery_state` AS `id_surgery_state`,`a`.`schedule_start` AS `schedule_start`,`a`.`schedule_end` AS `schedule_end`,`a`.`setup_start` AS `setup_start`,`a`.`setup_end` AS `setup_end`,`a`.`current_start` AS `current_start`,`a`.`current_end` AS `current_end`,`a`.`patient` AS `patient`,`a`.`id_mv_surgeon` AS `id_mv_surgeon`,`a`.`surgeon` AS `surgeon`,`a`.`id_mv_surgery` AS `id_mv_surgery`,`a`.`surgery` AS `surgery`,`a`.`remarks` AS `remarks`,`a`.`report` AS `report`,`a`.`id_transport` AS `id_transport`,`GETISODATETIME`(`a`.`schedule_start`) AS `schedule0`,`GETISODATETIME`(`a`.`schedule_end`) AS `schedule1`,`GETISODATETIME`(`a`.`setup_start`) AS `setup0`,`GETISODATETIME`(`a`.`setup_end`) AS `setup1`,`GETISODATETIME`(`a`.`current_start`) AS `current0`,`GETISODATETIME`(`a`.`current_end`) AS `current1`,group_concat(distinct `c`.`id_surgery_tag` order by `c`.`surgery_tag` ASC separator ',') AS `tags`,group_concat(concat(`d`.`id_surgery_step`,'	',ifnull(`d`.`id_event_source`,'-1'),'	',ifnull(convert(`d`.`event_data` using utf8),''),'	',ifnull(convert(`GETISODATETIME`(`d`.`date_executed`) using utf8),'')) order by `d`.`id_surgery_step` ASC separator ',') AS `steps` from (((`surgeries` `a` join `surgery_maps` `b` on((`a`.`id_surgery_map` = `b`.`id_surgery_map`))) left join (select `x`.`id_surgery` AS `id_surgery`,`x`.`id_surgery_tag` AS `id_surgery_tag`,`y`.`surgery_tag` AS `surgery_tag` from (`surgery_surgery_tags` `x` join `surgery_tags` `y` on((`x`.`id_surgery_tag` = `y`.`id_surgery_tag`)))) `c` on((`a`.`id_surgery` = `c`.`id_surgery`))) left join `surgery_surgery_steps` `d` on((`a`.`id_surgery` = `d`.`id_surgery`))) group by `a`.`id_surgery`;

# -- surgeries x staff_members X beds
CREATE TABLE `surgery_map_staff_members_beds` (
  `id_surgery_map_staff_members_beds` INT NOT NULL AUTO_INCREMENT,
  `id_surgery_map` INT NOT NULL,
  `id_bed` INT NOT NULL,
  `id_staff_member_nt` INT NULL,
  `id_staff_member_nr` INT NULL,
  PRIMARY KEY (`id_surgery_map_staff_members_beds`),
  INDEX `fk_surgery_map_staff_members_beds_1_idx` (`id_surgery_map` ASC),
  INDEX `fk_surgery_map_staff_members_beds_2_idx` (`id_bed` ASC),
  INDEX `fk_surgery_map_staff_members_beds_3_idx` (`id_staff_member_nt` ASC),
  INDEX `fk_surgery_map_staff_members_beds_4_idx` (`id_staff_member_nr` ASC),
  UNIQUE INDEX `UNIQUE` (`id_surgery_map` ASC, `id_bed` ASC),
  CONSTRAINT `fk_surgery_map_staff_members_beds_1`
    FOREIGN KEY (`id_surgery_map`)
    REFERENCES `surgery_maps` (`id_surgery_map`)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
  CONSTRAINT `fk_surgery_map_staff_members_beds_2`
    FOREIGN KEY (`id_bed`)
    REFERENCES `beds` (`id_bed`)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
  CONSTRAINT `fk_surgery_map_staff_members_beds_3`
    FOREIGN KEY (`id_staff_member_nt`)
    REFERENCES `staff_members` (`id_staff_member`)
    ON DELETE SET NULL
    ON UPDATE CASCADE,
  CONSTRAINT `fk_surgery_map_staff_members_beds_4`
    FOREIGN KEY (`id_staff_member_nr`)
    REFERENCES `staff_members` (`id_staff_member`)
    ON DELETE SET NULL
    ON UPDATE CASCADE);

DELIMITER $$
CREATE PROCEDURE `createSurgeryRoomStaff`(mapId INT)
BEGIN
    DELETE FROM surgery_map_staff_members_beds WHERE id_surgery_map=mapId;
	SELECT id_surgery_map INTO @sourceMapId FROM surgery_maps
    WHERE map_date < (SELECT map_date FROM surgery_maps WHERE id_surgery_map=mapId)
    ORDER BY map_date DESC LIMIT 1;
    IF @sourceMapId IS NULL THEN
		INSERT INTO surgery_map_staff_members_beds (id_surgery_map, id_bed)
        SELECT mapId, id_bed FROM beds WHERE id_surgical_center IS NOT NULL;
    ELSE
		INSERT INTO surgery_map_staff_members_beds (id_surgery_map, id_bed, id_staff_member_nt, id_staff_member_nr)
        SELECT mapId, a.id_bed, b.id_staff_member_nt, b.id_staff_member_nr
        FROM beds a 
        LEFT JOIN surgery_map_staff_members_beds b ON a.id_bed=b.id_bed AND b.id_surgery_map=@sourceMapId
        WHERE a.id_surgical_center IS NOT NULL;
    END IF;
END$$
DELIMITER ;

# -- Rauland SIP
INSERT INTO `event_sources` (`id_event_source`, `event_source`) VALUES ('9', 'Rauland SIP');
INSERT INTO `alarm_types` (`id_alarm_type`, `alarm_type`) VALUES ('29', 'Rauland SIP: mensagem inválida');

# -- Pause limit
ALTER TABLE `handset_log` ADD INDEX `index8` (`check_time` ASC);
UPDATE text_applications SET code='var pkg = com.sh.multitone.server.spectralink.textservice;\nimportPackage(pkg);\ndefineClass(Menu);\ndefineClass(MenuQuery);\ndefineClass(ItemAction);\ndefineClass(ActionItem);\ndefineClass(DisplayText);\nvar pkgutil = com.sh.multitone.server.util;\nimportPackage(pkgutil);\n\nvar current = HTM.getPauseLimit(TS.from);\nLOG.debug(\'[\' + TS.from + \':\' + current + \']\');\n\nvar time = [ 30, 60, 90, 120, 150, 180 ];\ntry {\n    var now = new Date();\n    var t0 = parseTime(ARGS.dayStart);\n    var t1 = parseTime(ARGS.dayEnd);\n    var d0 = new Date(now.getFullYear(), now.getMonth(), now.getDate(), t0.h, t0.m);\n    var d1 = new Date(now.getFullYear(), now.getMonth(), now.getDate(), t1.h, t1.m);\n    if (now < d0 || now > d1) {\n        time = ARGS.nightMinutes;\n    } else {\n        time = ARGS.dayMinutes;\n    }\n} catch (e) {\n    LOG.error(e);\n}\n\nif (current === null) {\n	if (!isPauseAllowed()) {\n		var dt = TS.getFinalMessage(\"Apenas 1 pausa é permitida num período de 24hs\");\n		TS.sendDisplay(dt);\n	} else {\n		var mqo = {\n			query: function(m) {\n				time.forEach(function(t) {\n				var iao = {\n						execute: function(menu,item) {\n							var dt = TS.getFinalMessage(HTM.setPause(TS.from, t));\n							TS.sendDisplay(dt);\n						}\n					}\n					var ia = new JavaAdapter(pkg.ItemAction, iao);\n					var item = new ActionItem(\"Pausa: \" + t + \"min\", t, ia);\n					menu.addItem(item);\n				});\n			}\n		}\n		var mq = new JavaAdapter(pkg.MenuQuery, mqo);\n		var menu = new Menu(TS, null, mq);\n		menu.doQuery();\n		TS.sendMenu(menu);\n	}\n} else {\n	var dto = {\n	    key: function(key) {\n        		if (key.equals(\"ok\")) { // java.lang.String\n        			var dt = TS.getFinalMessage(HTM.setPause(TS.from, 0));\n        			TS.sendDisplay(dt);\n        		} else {\n        			TS.sendRelease();\n        		}\n        }\n	}\n    var dt = new JavaAdapter(pkg.DisplayText, dto);\n    dt.text = \'Ramal em pausa até \' + current + \'. Pressione OK para finalizar a pausa\';\n	TS.sendDisplay(dt);\n}\n\nfunction parseTime(time) {\n    var s = time.split(\'\\:\');\n    return { h: parseInt(s[0]), m: parseInt(s[1]) };\n}\n\nfunction isPauseAllowed() {\n	var con = null;\n	var ps = null;\n	var r = null;\n	\n	try {\n		con = Tools.getCon();\n		ps = con.prepareStatement(\"\\\nSELECT check_time \\\nFROM handset_log \\\nWHERE id_staff_member=(SELECT id_staff_member FROM handsets WHERE address=?) \\\nAND id_handset_log_src=7 ORDER BY check_time DESC LIMIT 1\");\n		ps.setString(1, TS.from);\n		LOG.error(Tools.stripObject(ps));\n		r = ps.executeQuery();\n		if (!r.next()) {\n			return true;\n		} else {\n			var day = 24*60*60*1000;\n			var checkTime = r.getLong(\"check_time\");\n			var diff = new Date().getTime() - checkTime;\n			LOG.error(\"diff={}\", diff);\n			return diff >= day;\n		}\n	} catch (e) {\n		LOG.error(\"isPauseAllowed: {}\", e);\n		return false;\n	} finally {\n		DbUtils.closeQuietly(con, ps, r);\n	}			\n}\n' WHERE id_text_application=5;

# -- CC view_surgeries bug
DROP VIEW view_surgeries;
CREATE VIEW `view_surgeries` AS select `b`.`map_date` AS `map_date`,`a`.`id_surgery` AS `id_surgery`,`a`.`id_surgery_map` AS `id_surgery_map`,`a`.`id_original_surgery_map` AS `id_original_surgery_map`,`a`.`id_mv` AS `id_mv`,`a`.`id_bed` AS `id_bed`,`a`.`id_surgery_state` AS `id_surgery_state`,`a`.`schedule_start` AS `schedule_start`,`a`.`schedule_end` AS `schedule_end`,`a`.`setup_start` AS `setup_start`,`a`.`setup_end` AS `setup_end`,`a`.`current_start` AS `current_start`,`a`.`current_end` AS `current_end`,`a`.`patient` AS `patient`,`a`.`id_mv_surgeon` AS `id_mv_surgeon`,`a`.`surgeon` AS `surgeon`,`a`.`id_mv_surgery` AS `id_mv_surgery`,`a`.`surgery` AS `surgery`,`a`.`remarks` AS `remarks`,`a`.`report` AS `report`,`a`.`id_transport` AS `id_transport`,`GETISODATETIME`(`a`.`schedule_start`) AS `schedule0`,`GETISODATETIME`(`a`.`schedule_end`) AS `schedule1`,`GETISODATETIME`(`a`.`setup_start`) AS `setup0`,`GETISODATETIME`(`a`.`setup_end`) AS `setup1`,`GETISODATETIME`(`a`.`current_start`) AS `current0`,`GETISODATETIME`(`a`.`current_end`) AS `current1`,(select group_concat(`y`.`id_surgery_tag` order by `y`.`surgery_tag` ASC separator ',') from (`surgery_surgery_tags` `x` join `surgery_tags` `y` on((`x`.`id_surgery_tag` = `y`.`id_surgery_tag`))) where (`x`.`id_surgery` = `a`.`id_surgery`)) AS `tags`,group_concat(concat(`c`.`id_surgery_step`,'	',ifnull(`c`.`id_event_source`,'-1'),'	',ifnull(convert(`c`.`event_data` using utf8),''),'	',ifnull(convert(`GETISODATETIME`(`c`.`date_executed`) using utf8),'')) order by `c`.`id_surgery_step` ASC separator ',') AS `steps` from ((`surgeries` `a` join `surgery_maps` `b` on((`a`.`id_surgery_map` = `b`.`id_surgery_map`))) join `surgery_surgery_steps` `c` on((`a`.`id_surgery` = `c`.`id_surgery`))) group by `a`.`id_surgery`;

# -- patient_delays
CREATE TABLE `patient_delays` (
  `id_patient_delay` int(11) NOT NULL AUTO_INCREMENT,
  `patient_delay` varchar(255) NOT NULL,
  PRIMARY KEY (`id_patient_delay`),
  UNIQUE KEY `patient_delay_UNIQUE` (`patient_delay`)
) ENGINE=InnoDB DEFAULT CHARSET=latin1;

ALTER TABLE `surgeries` 
ADD COLUMN `id_patient_delay` INT NULL AFTER `id_transport`,
ADD INDEX `fk_surgeries_6_idx` (`id_patient_delay` ASC);
ALTER TABLE `surgeries` 
ADD CONSTRAINT `fk_surgeries_6`
  FOREIGN KEY (`id_patient_delay`)
  REFERENCES `patient_delays` (`id_patient_delay`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;

DROP VIEW view_surgeries;
CREATE VIEW `view_surgeries` AS select `b`.`map_date` AS `map_date`,`a`.`id_surgery` AS `id_surgery`,`a`.`id_surgery_map` AS `id_surgery_map`,`a`.`id_original_surgery_map` AS `id_original_surgery_map`,`a`.`id_mv` AS `id_mv`,`a`.`id_bed` AS `id_bed`,`a`.`id_surgery_state` AS `id_surgery_state`,`a`.`schedule_start` AS `schedule_start`,`a`.`schedule_end` AS `schedule_end`,`a`.`setup_start` AS `setup_start`,`a`.`setup_end` AS `setup_end`,`a`.`current_start` AS `current_start`,`a`.`current_end` AS `current_end`,`a`.`patient` AS `patient`,`a`.`id_mv_surgeon` AS `id_mv_surgeon`,`a`.`surgeon` AS `surgeon`,`a`.`id_mv_surgery` AS `id_mv_surgery`,`a`.`surgery` AS `surgery`,`a`.`remarks` AS `remarks`,`a`.`report` AS `report`,`a`.`id_transport` AS `id_transport`,`GETISODATETIME`(`a`.`schedule_start`) AS `schedule0`,`GETISODATETIME`(`a`.`schedule_end`) AS `schedule1`,`GETISODATETIME`(`a`.`setup_start`) AS `setup0`,`GETISODATETIME`(`a`.`setup_end`) AS `setup1`,`GETISODATETIME`(`a`.`current_start`) AS `current0`,`GETISODATETIME`(`a`.`current_end`) AS `current1`,(select group_concat(`y`.`id_surgery_tag` order by `y`.`surgery_tag` ASC separator ',') from (`surgery_surgery_tags` `x` join `surgery_tags` `y` on((`x`.`id_surgery_tag` = `y`.`id_surgery_tag`))) where (`x`.`id_surgery` = `a`.`id_surgery`)) AS `tags`,group_concat(concat(`c`.`id_surgery_step`,'	',ifnull(`c`.`id_event_source`,'-1'),'	',ifnull(convert(`c`.`event_data` using utf8),''),'	',ifnull(convert(`GETISODATETIME`(`c`.`date_executed`) using utf8),'')) order by `c`.`id_surgery_step` ASC separator ',') AS `steps`,`a`.`id_patient_delay` AS `id_patient_delay`,`d`.`patient_delay` AS `patient_delay` from (((`surgeries` `a` join `surgery_maps` `b` on((`a`.`id_surgery_map` = `b`.`id_surgery_map`))) join `surgery_surgery_steps` `c` on((`a`.`id_surgery` = `c`.`id_surgery`))) left join `patient_delays` `d` on((`a`.`id_patient_delay` = `d`.`id_patient_delay`))) group by `a`.`id_surgery`;

# -- test_sip_rauland.bat helper
CREATE VIEW view_test_rauland_sip AS
SELECT GROUP_CONCAT(CONCAT(r5_ext_wing, '.', r5_ext_room, '.', r5_ext) ORDER BY r5_ext_wing, r5_ext_room, r5_ext SEPARATOR ' ') AS sip_test_data
FROM view_beds
WHERE r5_ext IS NOT NULL AND r5_ext_room IS NOT NULL AND r5_ext_wing IS NOT NULL;

# -- man down + battery & signal handset alarms

# -- msf_alarm_setup is now drepecated
ALTER TABLE `handsets` 
DROP FOREIGN KEY `fk_handsets_1`;
ALTER TABLE `handsets` 
DROP COLUMN `id_msf_alarm_setup`,
DROP INDEX `fk_handsets_1_idx` ;

DROP TABLE msf_alarm_handsets;
DROP TABLE msf_alarm_setup;
DROP VIEW view_msf_alarm_setup;

# -- handset_alarm_setup superceeds msf_alarm_setup
CREATE TABLE `handset_alarm_setup` (
  `id_handset_alarm_setup` INT NOT NULL AUTO_INCREMENT,
  `handset_alarm_setup` VARCHAR(255) NOT NULL,
  `setup` TEXT NOT NULL,
  PRIMARY KEY (`id_handset_alarm_setup`),
  UNIQUE INDEX `handset_alarm_setup_UNIQUE` (`handset_alarm_setup` ASC));

# -- staff_members now own the alarm setup
ALTER TABLE `staff_members` 
ADD COLUMN `id_handset_alarm_setup` INT NULL AFTER `id_staff_member`,
ADD INDEX `fk_staff_members_handset_alarm_setup_idx` (`id_handset_alarm_setup` ASC);
ALTER TABLE `staff_members` 
ADD CONSTRAINT `fk_staff_members_handset_alarm_setup`
  FOREIGN KEY (`id_handset_alarm_setup`)
  REFERENCES `handset_alarm_setup` (`id_handset_alarm_setup`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;
  
# -- man down only work on specific models
CREATE TABLE `handset_models` (
  `id_handset_model` INT NOT NULL AUTO_INCREMENT,
  `handset_model` VARCHAR(64) NOT NULL,
  PRIMARY KEY (`id_handset_model`),
  UNIQUE INDEX `handset_model_UNIQUE` (`handset_model` ASC)) AUTO_INCREMENT=1;

INSERT INTO `handset_models` (`handset_model`) VALUES ('76xx, 77xx');
INSERT INTO `handset_models` (`handset_model`) VALUES ('7640, 7740');
  
# -- handsets: new rpn indexes, drop unused alarm setup columns, new fk to handset_models, new col for alarm sensor
ALTER TABLE `handsets` 
DROP COLUMN `alarm_signal_errors`,
DROP COLUMN `alarm_battery_level`,
DROP COLUMN `check_interval`,
ADD COLUMN `sensor` INT NULL AFTER `charging`,
ADD COLUMN `id_handset_model` INT NOT NULL DEFAULT 1 AFTER `id_staff_member`,
ADD INDEX `fk_handsets_handset_models_idx` (`id_handset_model` ASC),
ADD INDEX `index5` (`rpn0` ASC),
ADD INDEX `index6` (`rpn1` ASC),
ADD INDEX `index7` (`rpn2` ASC),
ADD INDEX `index8` (`rpn3` ASC),
ADD INDEX `index9` (`rpn4` ASC);
ALTER TABLE `handsets` 
ADD CONSTRAINT `fk_handsets_handset_models`
  FOREIGN KEY (`id_handset_model`)
  REFERENCES `handset_models` (`id_handset_model`)
  ON DELETE RESTRICT
  ON UPDATE CASCADE;
    
# -- base_stations: we do care about antenna labels now
CREATE TABLE `base_stations` (
  `id_base_station` INT NOT NULL AUTO_INCREMENT,
  `base_station` VARCHAR(255) NOT NULL,
  `rpn` INT NOT NULL,
  PRIMARY KEY (`id_base_station`),
  UNIQUE INDEX `base_station_UNIQUE` (`base_station` ASC),
  UNIQUE INDEX `rpn_UNIQUE` (`rpn` ASC));

# -- handset_log: missing rpn indexes for faster filtering
ALTER TABLE `handset_log` 
ADD INDEX `index9` (`rpn0` ASC),
ADD INDEX `index10` (`rpn1` ASC),
ADD INDEX `index11` (`rpn2` ASC),
ADD INDEX `index12` (`rpn3` ASC),
ADD INDEX `index13` (`rpn4` ASC);

# -- 2 new handset_log_srcs
INSERT INTO handset_log_srcs (id_handset_log_src, handset_log_src)
VALUES (9, 'SENSOR_ALARM'), (10, 'SENSOR_RESTORE');

# -- handset_events: new daemon HandestEventsDaemon
# -- no SYS_RESUME for these events...
CREATE TABLE `handset_events` (
  `id_handset_event` int(11) NOT NULL AUTO_INCREMENT,
  `id_handset` int(11) NOT NULL,
  `id_staff_member` int(11) NULL,
  `rpn0` int(11) NOT NULL,
  `rssi0` int(1) NOT NULL,
  `rpn1` int(11) NULL,
  `rssi1` int(1) NULL,
  `rpn2` int(11) NULL,
  `rssi2` int(1) NULL,
  `rpn3` int(11) NULL,
  `rssi3` int(1) NULL,
  `rpn4` int(11) NULL,
  `rssi4` int(1) NULL,
  `t0` bigint(20) NOT NULL,
  `t0_event_source` int(11) NOT NULL,
  `t0_event_data` varchar(45) NOT NULL,
  `t1` bigint(20) DEFAULT NULL,
  `t1_event_source` int(11) DEFAULT NULL,
  `t1_event_data` varchar(45) DEFAULT NULL,
  `t2` bigint(20) DEFAULT NULL,
  `t2_event_source` int(11) DEFAULT NULL,
  `t2_event_data` varchar(45) DEFAULT NULL,
  `t3` bigint(20) DEFAULT NULL,
  `t3_event_source` int(11) DEFAULT NULL,
  `t3_event_data` varchar(45) DEFAULT NULL,
  `restore_time` bigint(20) DEFAULT NULL,
  `ack_time` bigint(20) DEFAULT NULL,
  `accept_time` int(11) DEFAULT NULL,
  `response_time` int(11) DEFAULT NULL,
  `activity_time` int(11) DEFAULT NULL,
  `total_time` int(11) DEFAULT NULL,
  `cancel_reason` varchar(255) DEFAULT NULL,
  `remarks` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id_handset_event`),
  KEY `fk_handset_events_handsets_idx` (`id_handset`),
  KEY `fk_handset_events_staff_members_idx` (`id_staff_member`),
  KEY `fk_handset_events_t0_event_source_idx` (`t0_event_source`),
  KEY `fk_handset_events_t1_event_source_idx` (`t1_event_source`),
  KEY `fk_handset_events_t2_event_source_idx` (`t2_event_source`),
  KEY `fk_handset_events_t3_event_source_idx` (`t3_event_source`),
  KEY `INDEX_rpn0` (`rpn0`),
  KEY `INDEX_rssi0` (`rssi0`),
  KEY `INDEX_rpn1` (`rpn1`),
  KEY `INDEX_rssi1` (`rssi1`),
  KEY `INDEX_rpn2` (`rpn2`),
  KEY `INDEX_rssi2` (`rssi2`),
  KEY `INDEX_rpn3` (`rpn3`),
  KEY `INDEX_rssi3` (`rssi3`),
  KEY `INDEX_rpn4` (`rpn4`),
  KEY `INDEX_rssi5` (`rssi4`),
  KEY `INDEX_t0` (`t0`),
  KEY `INDEX_t1` (`t1`),
  KEY `INDEX_t2` (`t2`),
  KEY `INDEX_t3` (`t3`),
  KEY `INDEX_t0_event_data` (`t0_event_data`),
  KEY `INDEX_t1_event_data` (`t1_event_data`),
  KEY `INDEX_t2_event_data` (`t2_event_data`),
  KEY `INDEX_t3_event_data` (`t3_event_data`),
  KEY `INDEX_restore` (`restore_time`),
  KEY `INDEX_ack` (`ack_time`),
  KEY `INDEX_response` (`response_time`),
  KEY `INDEX_activity` (`activity_time`),
  KEY `INDEX_total` (`total_time`),
  KEY `INDEX_cancel_reason` (`cancel_reason`),
  KEY `INDEX_remarks` (`remarks`),
  KEY `INDEX_accept` (`accept_time`),
  CONSTRAINT `fk_handset_events_handsets` FOREIGN KEY (`id_handset`) REFERENCES `handsets` (`id_handset`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_handset_events_staff_members` FOREIGN KEY (`id_staff_member`) REFERENCES `staff_members` (`id_staff_member`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `fk_handset_events_t0_event_source` FOREIGN KEY (`t0_event_source`) REFERENCES `event_sources` (`id_event_source`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_handset_events_t1_event_source` FOREIGN KEY (`t1_event_source`) REFERENCES `event_sources` (`id_event_source`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_handset_events_t2_event_source` FOREIGN KEY (`t2_event_source`) REFERENCES `event_sources` (`id_event_source`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_handset_events_t3_event_source` FOREIGN KEY (`t3_event_source`) REFERENCES `event_sources` (`id_event_source`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=latin1;
	
# -- msf_log: a new fk to handset_events
ALTER TABLE `msf_log` 
ADD COLUMN `id_handset_event` INT NULL AFTER `id_transport`,
ADD INDEX `fk_msf_log_7_idx` (`id_handset_event` ASC);
ALTER TABLE `msf_log` 
ADD CONSTRAINT `fk_msf_log_7`
  FOREIGN KEY (`id_handset_event`)
  REFERENCES `handset_events` (`id_handset_event`)
  ON DELETE CASCADE
  ON UPDATE CASCADE;

# -- view update
DROP VIEW view_handset_log;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_handset_log` AS select `a`.`id_handset_log` AS `id_handset_log`,`a`.`id_handset` AS `id_handset`,`a`.`id_handset_log_src` AS `id_handset_log_src`,`d`.`endpoint_release` AS `release_reason`,`a`.`battery` AS `battery`,`a`.`check_time` AS `check_time`,`a`.`charging` AS `charging`,ifnull(`f`.`base_station`,`a`.`rpn0`) AS `rpn0`,`a`.`rssi0` AS `rssi0`,ifnull(`g`.`base_station`,`a`.`rpn1`) AS `rpn1`,`a`.`rssi1` AS `rssi1`,ifnull(`h`.`base_station`,`a`.`rpn2`) AS `rpn2`,`a`.`rssi2` AS `rssi2`,ifnull(`i`.`base_station`,`a`.`rpn3`) AS `rpn3`,`a`.`rssi3` AS `rssi3`,ifnull(`j`.`base_station`,`a`.`rpn4`) AS `rpn4`,`a`.`rssi4` AS `rssi4`,((`a`.`battery` * 100) / 7) AS `battery_perc`,((`a`.`rssi0` * 100) / 128) AS `rssi0_perc`,((`a`.`rssi1` * 100) / 128) AS `rssi1_perc`,((`a`.`rssi2` * 100) / 128) AS `rssi2_perc`,((`a`.`rssi3` * 100) / 128) AS `rssi3_perc`,((`a`.`rssi4` * 100) / 128) AS `rssi4_perc`,date_format(from_unixtime(((`a`.`check_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `check_date`,`b`.`address` AS `address`,`b`.`handset` AS `handset`,`c`.`handset_log_src` AS `handset_log_src`,`a`.`id_staff_member` AS `id_staff_member`,`e`.`staff_member` AS `staff_member` from (((((((((`handset_log` `a` left join `handsets` `b` on((`a`.`id_handset` = `b`.`id_handset`))) left join `handset_log_srcs` `c` on((`a`.`id_handset_log_src` = `c`.`id_handset_log_src`))) left join `endpoint_releases` `d` on((`a`.`release_reason` = `d`.`id_endpoint_release`))) left join `staff_members` `e` on((`a`.`id_staff_member` = `e`.`id_staff_member`))) left join `base_stations` `f` on((`a`.`rpn0` = `f`.`rpn`))) left join `base_stations` `g` on((`a`.`rpn1` = `g`.`rpn`))) left join `base_stations` `h` on((`a`.`rpn2` = `h`.`rpn`))) left join `base_stations` `i` on((`a`.`rpn3` = `i`.`rpn`))) left join `base_stations` `j` on((`a`.`rpn4` = `j`.`rpn`)));
DROP VIEW view_handsets;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_handsets` AS select `a`.`id_handset` AS `id_handset`,`a`.`address` AS `address`,`a`.`handset` AS `handset`,`a`.`id_handset_model` AS `id_handset_model`,`m`.`handset_model` AS `handset_model`,concat(`a`.`handset`,' (',`a`.`address`,')') AS `handset_desc`,`a`.`check_time` AS `check_time`,date_format(from_unixtime(((`a`.`check_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `check_date`,concat('',sec_to_time((unix_timestamp(now()) - ((`a`.`check_time` / 1000) DIV 1)))) AS `check_elapsed`,`a`.`battery` AS `battery`,`a`.`charging` AS `charging`,`a`.`sensor` AS `sensor`,ifnull(`e`.`base_station`,`a`.`rpn0`) AS `rpn0`,`a`.`rssi0` AS `rssi0`,ifnull(`f`.`base_station`,`a`.`rpn1`) AS `rpn1`,`a`.`rssi1` AS `rssi1`,ifnull(`g`.`base_station`,`a`.`rpn2`) AS `rpn2`,`a`.`rssi2` AS `rssi2`,ifnull(`h`.`base_station`,`a`.`rpn3`) AS `rpn3`,`a`.`rssi3` AS `rssi3`,ifnull(`i`.`base_station`,`a`.`rpn4`) AS `rpn4`,`a`.`rssi4` AS `rssi4`,`b`.`id_staff_member` AS `id_staff_member`,`b`.`staff_member` AS `staff_member`,`b`.`registration` AS `registration`,`b`.`login_time` AS `login_time`,`b`.`pause_limit` AS `pause_limit`,date_format(from_unixtime(((`b`.`login_time` / 1000) DIV 1)),'%d/%m/%Y %H:%i:%s') AS `login_date`,group_concat(if((`d`.`id_staff_group_type` = 1),1,0) order by `d`.`staff_group` ASC separator ',') AS `group_transports`,(select group_concat(`x`.`id_staff_group` order by `y`.`staff_group` ASC separator ',') from (`staff_member_groups` `x` join `staff_groups` `y` on((`x`.`id_staff_group` = `y`.`id_staff_group`))) where (`x`.`id_staff_member` = `a`.`id_staff_member`) group by `a`.`id_staff_member`) AS `staff_group_ids`,(select group_concat(`y`.`staff_group` order by `y`.`staff_group` ASC separator ',') from (`staff_member_groups` `x` join `staff_groups` `y` on((`x`.`id_staff_group` = `y`.`id_staff_group`))) where (`x`.`id_staff_member` = `a`.`id_staff_member`) group by `a`.`id_staff_member`) AS `staff_group_list`,(select group_concat(`y`.`id_staff_group_type` order by `y`.`staff_group` ASC separator ',') from (`staff_member_groups` `x` join `staff_groups` `y` on((`x`.`id_staff_group` = `y`.`id_staff_group`))) where (`x`.`id_staff_member` = `a`.`id_staff_member`) group by `a`.`id_staff_member`) AS `staff_group_types`,concat('',sec_to_time((((`b`.`pause_limit` / 1000) DIV 1) - unix_timestamp(now())))) AS `pause_remaining`,if((sum(if((`d`.`id_staff_group_type` = 1),1,0)) > 0),TRUE,FALSE) AS `has_transport` from (((((((((`handsets` `a` join `handset_models` `m` on((`a`.`id_handset_model` = `m`.`id_handset_model`))) left join `staff_members` `b` on((`a`.`id_staff_member` = `b`.`id_staff_member`))) left join `staff_member_groups` `c` on((`b`.`id_staff_member` = `c`.`id_staff_member`))) left join `staff_groups` `d` on((`c`.`id_staff_group` = `d`.`id_staff_group`))) left join `base_stations` `e` on((`a`.`rpn0` = `e`.`rpn`))) left join `base_stations` `f` on((`a`.`rpn1` = `f`.`rpn`))) left join `base_stations` `g` on((`a`.`rpn2` = `g`.`rpn`))) left join `base_stations` `h` on((`a`.`rpn3` = `h`.`rpn`))) left join `base_stations` `i` on((`a`.`rpn4` = `i`.`rpn`))) group by `a`.`id_handset`;
DROP VIEW view_staff_members;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_staff_members` AS select `a`.`id_staff_member` AS `id_staff_member`,`a`.`staff_member` AS `staff_member`,`a`.`registration` AS `registration`,`a`.`pager` AS `pager`,`a`.`card` AS `card`,`a`.`remarks` AS `remarks`,`a`.`last_task` AS `last_task`,`a`.`login_data` AS `login_data`,`a`.`data_label` AS `data_label`,`a`.`timeouts` AS `timeouts`,`a`.`rejections` AS `rejections`,`a`.`calls` AS `calls`,`a`.`login_time` AS `login_time`,`a`.`pause_limit` AS `pause_limit`,`a`.`id_handset_alarm_setup` AS `id_handset_alarm_setup`,`d`.`handset_alarm_setup` AS `handset_alarm_setup`,if((sum(if((`c`.`id_staff_group_type` = 1),1,0)) > 0),1,0) AS `transport`,group_concat(`c`.`staff_group` order by `c`.`staff_group` ASC separator ',') AS `groups`,group_concat(`c`.`id_staff_group` order by `c`.`id_staff_group` ASC separator ',') AS `id_groups` from (((`staff_members` `a` left join `staff_member_groups` `b` on((`a`.`id_staff_member` = `b`.`id_staff_member`))) left join `staff_groups` `c` on((`b`.`id_staff_group` = `c`.`id_staff_group`))) left join `handset_alarm_setup` `d` on((`a`.`id_handset_alarm_setup` = `d`.`id_handset_alarm_setup`))) group by `a`.`id_staff_member` order by `a`.`staff_member`;

# -- new views
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_handset_events` AS select `a`.`id_handset_event` AS `id_handset_event`,`a`.`id_handset` AS `id_handset`,`c`.`handset` AS `handset`,`c`.`address` AS `address`,`a`.`id_staff_member` AS `id_staff_member`,`b`.`staff_member` AS `staff_member`,`a`.`t0` AS `t0`,`es0`.`event_source` AS `t0_event_source`,`a`.`t0_event_source` AS `id_t0_event_source`,`a`.`t0_event_data` AS `t0_event_data`,`a`.`t1` AS `t1`,`es1`.`event_source` AS `t1_event_source`,`a`.`t1_event_source` AS `id_t1_event_source`,`a`.`t1_event_data` AS `t1_event_data`,`a`.`t2` AS `t2`,`es2`.`event_source` AS `t2_event_source`,`a`.`t2_event_source` AS `id_t2_event_source`,`a`.`t2_event_data` AS `t2_event_data`,`es3`.`event_source` AS `t3_event_source`,`a`.`t3` AS `t3`,`a`.`t3_event_source` AS `id_t3_event_source`,`a`.`t3_event_data` AS `t3_event_data`,`a`.`cancel_reason` AS `cancel_reason`,`a`.`remarks` AS `remarks`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y') AS `t0_day`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`a`.`t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t1_date`,date_format(from_unixtime((`a`.`t2` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t2_date`,date_format(from_unixtime((`a`.`t3` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t3_date`,`a`.`accept_time` AS `accept_time`,`a`.`response_time` AS `response_time`,`a`.`activity_time` AS `activity_time`,`a`.`total_time` AS `total_time`,`a`.`restore_time` AS `restore`,`a`.`ack_time` AS `ack`,date_format(from_unixtime((`a`.`restore_time` / 1000)),'%d/%m/%Y %H:%i:%s') AS `restore_date`,date_format(from_unixtime((`a`.`ack_time` / 1000)),'%d/%m/%Y %H:%i:%s') AS `ack_date`,concat('',sec_to_time(`a`.`accept_time`)) AS `accept`,concat('',sec_to_time(`a`.`response_time`)) AS `response`,concat('',sec_to_time(`a`.`activity_time`)) AS `activity`,concat('',sec_to_time(`a`.`total_time`)) AS `total`,ifnull(`f`.`base_station`,`a`.`rpn0`) AS `rpn0`,`a`.`rssi0` AS `rssi0`,ifnull(`g`.`base_station`,`a`.`rpn1`) AS `rpn1`,`a`.`rssi1` AS `rssi1`,ifnull(`h`.`base_station`,`a`.`rpn2`) AS `rpn2`,`a`.`rssi2` AS `rssi2`,ifnull(`i`.`base_station`,`a`.`rpn3`) AS `rpn3`,`a`.`rssi3` AS `rssi3`,ifnull(`j`.`base_station`,`a`.`rpn4`) AS `rpn4`,`a`.`rssi4` AS `rssi4`,((`a`.`rssi0` * 100) / 128) AS `rssi0_perc`,((`a`.`rssi1` * 100) / 128) AS `rssi1_perc`,((`a`.`rssi2` * 100) / 128) AS `rssi2_perc`,((`a`.`rssi3` * 100) / 128) AS `rssi3_perc`,((`a`.`rssi4` * 100) / 128) AS `rssi4_perc` from (((((((((((`handset_events` `a` join `event_sources` `es0` on((`a`.`t0_event_source` = `es0`.`id_event_source`))) join `handsets` `c` on((`a`.`id_handset` = `c`.`id_handset`))) left join `event_sources` `es1` on((`a`.`t1_event_source` = `es1`.`id_event_source`))) left join `event_sources` `es2` on((`a`.`t2_event_source` = `es2`.`id_event_source`))) left join `event_sources` `es3` on((`a`.`t3_event_source` = `es3`.`id_event_source`))) left join `staff_members` `b` on((`a`.`id_staff_member` = `b`.`id_staff_member`))) left join `base_stations` `f` on((`a`.`rpn0` = `f`.`rpn`))) left join `base_stations` `g` on((`a`.`rpn1` = `g`.`rpn`))) left join `base_stations` `h` on((`a`.`rpn2` = `h`.`rpn`))) left join `base_stations` `i` on((`a`.`rpn3` = `i`.`rpn`))) left join `base_stations` `j` on((`a`.`rpn4` = `j`.`rpn`)));
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_msf_log3` AS select `a`.`id_msf_log` AS `id_msf_log`,`a`.`id_handset_event` AS `id_handset_event`,`b`.`address` AS `alarm_address`,`b`.`handset` AS `alarm_handset`,`b`.`staff_member` AS `alarm_staff_member`,`a`.`id_msf` AS `id_msf`,`a`.`id_handset` AS `id_handset`,`a`.`id_msf_state` AS `id_msf_state`,`a`.`reject` AS `reject`,`a`.`timeout` AS `timeout`,`a`.`out_of_range` AS `out_of_range`,`a`.`s0_t0` AS `s0_t0`,`a`.`s0_t1` AS `s0_t1`,`a`.`s1_t0` AS `s1_t0`,`a`.`s1_t1` AS `s1_t1`,`a`.`s2_t0` AS `s2_t0`,`a`.`s2_t1` AS `s2_t1`,((abs((`a`.`s0_t1` - `b`.`t0`)) / 1000) DIV 1) AS `s0_elapsed`,((abs((`a`.`s1_t1` - `a`.`s0_t1`)) / 1000) DIV 1) AS `s1_elapsed`,((abs((`a`.`s2_t1` - `a`.`s1_t1`)) / 1000) DIV 1) AS `s2_elapsed`,sec_to_time(floor((abs((`a`.`s0_t1` - `b`.`t0`)) / 1000))) AS `s0_elapsed_fmt`,sec_to_time(floor((abs((`a`.`s1_t1` - `a`.`s0_t1`)) / 1000))) AS `s1_elapsed_fmt`,sec_to_time(floor((abs((`a`.`s2_t1` - `a`.`s1_t1`)) / 1000))) AS `s2_elapsed_fmt`,date_format(from_unixtime((`a`.`s0_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s0_date`,date_format(from_unixtime((`a`.`s1_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s1_date`,date_format(from_unixtime((`a`.`s2_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s2_date`,`b`.`t0` AS `t0`,date_format(from_unixtime((`b`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`b`.`t0` / 1000)),'%H:%i:%s') AS `t0_time`,`g`.`msf_state` AS `msf_state`,`h`.`handset` AS `handset`,`h`.`address` AS `address`,concat(`h`.`address`,' (',ifnull(`i`.`staff_member`,`h`.`handset`),')') AS `handset_result`,concat(ifnull(`i`.`staff_member`,`h`.`handset`),' [',`g`.`msf_state`,' ',convert((case when (`a`.`id_msf_state` = 1) then sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) when (`a`.`id_msf_state` = 2) then sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) when (`a`.`id_msf_state` = 3) then sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) else '' end) using latin1),']') AS `result`,`i`.`id_staff_member` AS `id_staff_member`,`i`.`registration` AS `registration`,`i`.`staff_member` AS `staff_member` from ((((`msf_log` `a` join `view_handset_events` `b` on((`a`.`id_handset_event` = `b`.`id_handset_event`))) join `msf_states` `g` on((`a`.`id_msf_state` = `g`.`id_msf_state`))) join `handsets` `h` on((`a`.`id_handset` = `h`.`id_handset`))) left join `staff_members` `i` on((`a`.`id_staff_member` = `i`.`id_staff_member`)));


# -- transport_types: add patient BIT
ALTER TABLE transport_types ADD COLUMN patient BIT NOT NULL DEFAULT 1;

# -- centrak RTLS
CREATE TABLE `centrak_monitor_types` (
  `id_centrak_monitor_type` int(11) NOT NULL AUTO_INCREMENT,
  `centrak_monitor_type` varchar(45) COLLATE utf8_unicode_ci NOT NULL,
  PRIMARY KEY (`id_centrak_monitor_type`),
  UNIQUE KEY `centrak_monitor_type_UNIQUE` (`centrak_monitor_type`)
);

INSERT INTO centrak_monitor_types (centrak_monitor_type)
VALUES ('MONITOR'), ('VW'), ('DIM CADASTRO'), ('DIM BAIXA');

CREATE TABLE `centrak_monitors` (
  `id_centrak_monitor` int(11) NOT NULL AUTO_INCREMENT,
  `id_centrak_monitor_type` int(11) NOT NULL,
  `centrak_monitor` varchar(255) COLLATE utf8_unicode_ci NOT NULL,
  `monitor` int(11) NOT NULL,
  PRIMARY KEY (`id_centrak_monitor`),
  UNIQUE KEY `id_monitor_UNIQUE` (`monitor`),
  UNIQUE KEY `centrak_monitor_UNIQUE` (`centrak_monitor`),
  KEY `fk_centrak_monitors_1_idx` (`id_centrak_monitor_type`),
  CONSTRAINT `fk_centrak_monitors_1` FOREIGN KEY (`id_centrak_monitor_type`) REFERENCES `centrak_monitor_types` (`id_centrak_monitor_type`) ON UPDATE CASCADE
);

CREATE TABLE `bed_centrak_monitors` (
  `id_bed_centrak_monitor` int(11) NOT NULL AUTO_INCREMENT,
  `id_bed` int(11) NOT NULL,
  `id_centrak_monitor` int(11) NOT NULL,
  PRIMARY KEY (`id_bed_centrak_monitor`),
  UNIQUE KEY `id_centrak_monitor_UNIQUE` (`id_centrak_monitor`),
  KEY `fk_bed_centrak_monitors_1_idx` (`id_bed`),
  KEY `fk_bed_centrak_monitors_2_idx` (`id_centrak_monitor`),
  CONSTRAINT `fk_bed_centrak_monitors_1` FOREIGN KEY (`id_bed`) REFERENCES `beds` (`id_bed`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_bed_centrak_monitors_2` FOREIGN KEY (`id_centrak_monitor`) REFERENCES `centrak_monitors` (`id_centrak_monitor`) ON DELETE CASCADE ON UPDATE CASCADE
);

CREATE TABLE `centrak_tag_types` (
  `id_centrak_tag_type` int(11) NOT NULL AUTO_INCREMENT,
  `centrak_tag_type` varchar(45) COLLATE utf8_unicode_ci NOT NULL,
  PRIMARY KEY (`id_centrak_tag_type`),
  UNIQUE KEY `centrak_tag_type_UNIQUE` (`centrak_tag_type`)
);

INSERT INTO centrak_tag_types (centrak_tag_type)
VALUES ('PACIENTE'), ('EQUIPE'), ('EQUIPAMENTO');

CREATE TABLE `centrak_tags` (
  `id_centrak_tag` int(11) NOT NULL AUTO_INCREMENT,
  `id_centrak_tag_type` int(11) NOT NULL,
  `tag` int(11) NOT NULL,
  `checkin` bigint(20) NOT NULL,
  `checkout` bigint(20) DEFAULT NULL,
  `id_surgery` int(11) DEFAULT NULL,
  PRIMARY KEY (`id_centrak_tag`),
  KEY `fk_centrak_tags_1_idx` (`id_centrak_tag_type`),
  KEY `index3` (`tag`),
  KEY `index4` (`checkin`),
  KEY `index5` (`checkout`),
  KEY `fk_centrak_tags_2_idx` (`id_surgery`),
  CONSTRAINT `fk_centrak_tags_1` FOREIGN KEY (`id_centrak_tag_type`) REFERENCES `centrak_tag_types` (`id_centrak_tag_type`) ON UPDATE CASCADE,
  CONSTRAINT `fk_centrak_tags_2` FOREIGN KEY (`id_surgery`) REFERENCES `surgeries` (`id_surgery`) ON DELETE CASCADE ON UPDATE CASCADE
);

ALTER TABLE `surgeries` 
ADD COLUMN `id_centrak_tag` INT NULL AFTER `id_patient_delay`,
ADD INDEX `fk_surgeries_7_idx` (`id_centrak_tag` ASC),
ADD UNIQUE INDEX `map_tag_unique` (`id_surgery_map` ASC, `id_centrak_tag` ASC);
ALTER TABLE `surgeries` 
ADD CONSTRAINT `fk_surgeries_7`
  FOREIGN KEY (`id_centrak_tag`)
  REFERENCES `centrak_tags` (`id_centrak_tag`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;

CREATE TABLE `centrak_tag_tracking` (
  `id_centrak_tag_tracking` int(11) NOT NULL AUTO_INCREMENT,
  `id_centrak_tag` int(11) NOT NULL,
  `id_bed` int(11) NOT NULL,
  `id_centrak_monitor` int(11) NOT NULL,
  `t0` bigint(20) NOT NULL,
  `t1` bigint(20) DEFAULT NULL,
  PRIMARY KEY (`id_centrak_tag_tracking`),
  KEY `fk_centrak_tag_tracking_1_idx` (`id_centrak_tag`),
  KEY `fk_centrak_tag_tracking_2_idx` (`id_bed`),
  KEY `fk_centrak_tag_tracking_3_idx` (`id_centrak_monitor`),
  KEY `index5` (`t0`),
  KEY `index6` (`t1`),
  CONSTRAINT `fk_centrak_tag_tracking_1` FOREIGN KEY (`id_centrak_tag`) REFERENCES `centrak_tags` (`id_centrak_tag`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_centrak_tag_tracking_2` FOREIGN KEY (`id_bed`) REFERENCES `beds` (`id_bed`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_centrak_tag_tracking_3` FOREIGN KEY (`id_centrak_monitor`) REFERENCES `centrak_monitors` (`id_centrak_monitor`) ON DELETE CASCADE ON UPDATE CASCADE
);

INSERT INTO `alarm_types` (`id_alarm_type`, `alarm_type`) VALUES (30, 'Centrak: mensagem inválida');

CREATE VIEW `view_bed_centrak_monitors` AS select `a`.`id_bed_centrak_monitor` AS `id_bed_centrak_monitor`,`a`.`id_bed` AS `id_bed`,`a`.`id_centrak_monitor` AS `id_centrak_monitor`,`b`.`id_centrak_monitor_type` AS `id_centrak_monitor_type`,`b`.`centrak_monitor` AS `centrak_monitor`,`b`.`monitor` AS `monitor`,`c`.`building` AS `building`,`c`.`wing` AS `wing`,`c`.`room` AS `room`,`c`.`bed` AS `bed`,`c`.`beds` AS `beds` from ((`bed_centrak_monitors` `a` join `centrak_monitors` `b` on((`a`.`id_centrak_monitor` = `b`.`id_centrak_monitor`))) join `view_beds` `c` on((`a`.`id_bed` = `c`.`id_bed`)));
CREATE VIEW `view_centrak_tags` AS select `a`.`id_centrak_tag` AS `id_centrak_tag`,`a`.`id_centrak_tag_type` AS `id_centrak_tag_type`,`a`.`tag` AS `tag`,`a`.`checkin` AS `checkin`,`a`.`checkout` AS `checkout`,`a`.`id_surgery` AS `id_surgery`,`b`.`id_mv` AS `id_mv`,`b`.`patient` AS `patient`,date_format(from_unixtime((`b`.`setup_start` / 1000)),'%d/%m/%Y %H:%i:%s') AS `surgery_date` from (`centrak_tags` `a` left join `surgeries` `b` on((`a`.`id_surgery` = `b`.`id_surgery`)));

# -- surgeries synch
UPDATE surgery_notification_types SET surgery_notification_type='Cirurgia alterada no MV' WHERE id_surgery_notification_type=9;

# -- console escalation
ALTER TABLE `console_event_categories` 
ADD COLUMN `timeout` INT NOT NULL DEFAULT 0 AFTER `id_event_category`;
DROP VIEW view_consoles;
CREATE VIEW `view_consoles` AS select `a`.`id_console` AS `id_console`,`a`.`console` AS `console`,`a`.`address` AS `address`,`a`.`web_address` AS `web_address`,`a`.`auto_setup` AS `auto_setup`,`a`.`sip_address` AS `sip_address`,`a`.`sip_user` AS `sip_user`,`a`.`sip_pwd` AS `sip_pwd`,`a`.`volume` AS `volume`,`a`.`event_format` AS `event_format`,group_concat(concat(`c`.`event_category`,';',`c`.`id_event_category`,';',`b`.`timeout`) order by `c`.`event_category` ASC separator ',') AS `event_categories`,(select group_concat(`console_beds`.`id_bed` order by `console_beds`.`id_bed` ASC separator ',') from `console_beds` where (`console_beds`.`id_console` = `a`.`id_console`)) AS `id_beds` from ((`consoles` `a` left join `console_event_categories` `b` on((`a`.`id_console` = `b`.`id_console`))) left join `event_categories` `c` on((`b`.`id_event_category` = `c`.`id_event_category`))) group by `a`.`id_console`;

# -- MultitoneServer12 v

# -- assets
CREATE TABLE `assets` (
  `id_asset` int(11) NOT NULL AUTO_INCREMENT,
  `asset` varchar(128) COLLATE utf8_unicode_ci NOT NULL,
  `code` varchar(50) COLLATE utf8_unicode_ci NOT NULL,
  `remarks` varchar(255) CHARACTER SET utf8 DEFAULT NULL,
  `id_centrak_tag` int(11) DEFAULT NULL,
  PRIMARY KEY (`id_asset`),
  UNIQUE KEY `asset_UNIQUE` (`asset`),
  UNIQUE KEY `code_UNIQUE` (`code`),
  KEY `fk_assets_1_idx` (`id_centrak_tag`),
  CONSTRAINT `fk_assets_1` FOREIGN KEY (`id_centrak_tag`) REFERENCES `centrak_tags` (`id_centrak_tag`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_unicode_ci;

# -- staff_members x centrak_tags
ALTER TABLE `staff_members` 
ADD COLUMN `id_centrak_tag` INT NULL AFTER `pause_limit`,
ADD INDEX `fk_staff_members_centrak_tags_idx` (`id_centrak_tag` ASC);
ALTER TABLE `staff_members` 
ADD CONSTRAINT `fk_staff_members_centrak_tags`
  FOREIGN KEY (`id_centrak_tag`)
  REFERENCES `centrak_tags` (`id_centrak_tag`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;
  
# -- centrak_tags x staff_members x assets
ALTER TABLE `centrak_tags` 
ADD COLUMN `id_staff_member` INT NULL AFTER `id_surgery`,
ADD COLUMN `id_asset` INT NULL AFTER `id_staff_member`,
ADD INDEX `fk_centrak_tags_3_idx` (`id_staff_member` ASC),
ADD INDEX `fk_centrak_tags_4_idx` (`id_asset` ASC);
ALTER TABLE `centrak_tags` 
ADD CONSTRAINT `fk_centrak_tags_3`
  FOREIGN KEY (`id_staff_member`)
  REFERENCES `staff_members` (`id_staff_member`)
  ON DELETE CASCADE
  ON UPDATE CASCADE,
ADD CONSTRAINT `fk_centrak_tags_4`
  FOREIGN KEY (`id_asset`)
  REFERENCES `assets` (`id_asset`)
  ON DELETE CASCADE
  ON UPDATE CASCADE;

CREATE VIEW `view_assets` AS select `a`.`id_asset` AS `id_asset`,`a`.`asset` AS `asset`,`a`.`code` AS `code`,`a`.`remarks` AS `remarks`,`a`.`id_centrak_tag` AS `id_centrak_tag`,`b`.`tag` AS `tag`,`d`.`building` AS `building`,`d`.`wing` AS `wing`,`d`.`room` AS `room`,`d`.`bed` AS `bed`,`d`.`beds` AS `beds` from (((`assets` `a` left join `centrak_tags` `b` on((`a`.`id_centrak_tag` = `b`.`id_centrak_tag`))) left join `centrak_tag_tracking` `c` on(((`a`.`id_centrak_tag` = `c`.`id_centrak_tag`) and isnull(`c`.`t1`)))) left join `view_beds` `d` on((`c`.`id_bed` = `d`.`id_bed`)));
DROP VIEW view_staff_members;
CREATE VIEW `view_staff_members` AS select `a`.`id_staff_member` AS `id_staff_member`,`a`.`staff_member` AS `staff_member`,`a`.`registration` AS `registration`,`a`.`pager` AS `pager`,`a`.`card` AS `card`,`a`.`remarks` AS `remarks`,`a`.`last_task` AS `last_task`,`a`.`login_data` AS `login_data`,`a`.`data_label` AS `data_label`,`a`.`timeouts` AS `timeouts`,`a`.`rejections` AS `rejections`,`a`.`calls` AS `calls`,`a`.`login_time` AS `login_time`,`a`.`pause_limit` AS `pause_limit`,`a`.`id_handset_alarm_setup` AS `id_handset_alarm_setup`,`d`.`handset_alarm_setup` AS `handset_alarm_setup`,`a`.`id_centrak_tag` AS `id_centrak_tag`,`e`.`tag` AS `tag`,if((sum(if((`c`.`id_staff_group_type` = 1),1,0)) > 0),1,0) AS `transport`,group_concat(`c`.`staff_group` order by `c`.`staff_group` ASC separator ',') AS `groups`,group_concat(`c`.`id_staff_group` order by `c`.`id_staff_group` ASC separator ',') AS `id_groups`,`g`.`building` AS `building`,`g`.`wing` AS `wing`,`g`.`room` AS `room`,`g`.`bed` AS `bed`,`g`.`beds` AS `beds` from ((((((`staff_members` `a` left join `staff_member_groups` `b` on((`a`.`id_staff_member` = `b`.`id_staff_member`))) left join `staff_groups` `c` on((`b`.`id_staff_group` = `c`.`id_staff_group`))) left join `handset_alarm_setup` `d` on((`a`.`id_handset_alarm_setup` = `d`.`id_handset_alarm_setup`))) left join `centrak_tags` `e` on((`a`.`id_centrak_tag` = `e`.`id_centrak_tag`))) left join `centrak_tag_tracking` `f` on(((`e`.`id_centrak_tag` = `f`.`id_centrak_tag`) and isnull(`f`.`t1`)))) left join `view_beds` `g` on((`f`.`id_bed` = `g`.`id_bed`))) group by `a`.`id_staff_member`,`f`.`id_centrak_tag_tracking` order by `a`.`staff_member`;
DROP VIEW view_centrak_tags;
CREATE VIEW `view_centrak_tags` AS select `a`.`id_centrak_tag` AS `id_centrak_tag`,`a`.`id_centrak_tag_type` AS `id_centrak_tag_type`,`a`.`tag` AS `tag`,`a`.`checkin` AS `checkin`,`a`.`checkout` AS `checkout`,`a`.`id_surgery` AS `id_surgery`,`b`.`id_mv` AS `id_mv`,`b`.`patient` AS `patient`,date_format(from_unixtime((`b`.`setup_start` / 1000)),'%d/%m/%Y %H:%i:%s') AS `surgery_date`,`c`.`id_staff_member` AS `id_staff_member`,`c`.`staff_member` AS `staff_member`,`c`.`registration` AS `registration`,`d`.`id_asset` AS `id_asset`,`d`.`asset` AS `asset`,`d`.`code` AS `code` from (((`centrak_tags` `a` left join `surgeries` `b` on((`a`.`id_surgery` = `b`.`id_surgery`))) left join `staff_members` `c` on((`a`.`id_staff_member` = `c`.`id_staff_member`))) left join `assets` `d` on((`a`.`id_asset` = `d`.`id_asset`)));

# -- users: simple ip regexp auth 
ALTER TABLE `users`  
ADD COLUMN `ip_regexp` VARCHAR(255) NULL AFTER `preferences`;

DROP VIEW view_users;
CREATE VIEW `view_users` AS select `a`.`id_user` AS `id_user`,`a`.`id_user_rights` AS `id_user_rights`,`a`.`login` AS `login`,`a`.`md5_pwd` AS `md5_pwd`,`a`.`name` AS `name`,`a`.`ip_regexp` AS `ip_regexp`,`a`.`preferences` AS `preferences`,`b`.`user_rights` AS `user_rights`,(select group_concat(`y`.`alarm_type` order by `y`.`alarm_type` ASC separator ',') from (`user_alarm_types` `x` join `alarm_types` `y` on((`x`.`id_alarm_type` = `y`.`id_alarm_type`))) where (`x`.`id_user` = `a`.`id_user`)) AS `alarm_types`,(select group_concat(`x`.`id_alarm_type` order by `x`.`id_alarm_type` ASC separator ',') from (`user_alarm_types` `x` join `alarm_types` `y` on((`x`.`id_alarm_type` = `y`.`id_alarm_type`))) where (`x`.`id_user` = `a`.`id_user`)) AS `id_alarm_types`,(select group_concat(`x`.`id_bed` order by `x`.`id_bed` ASC separator ',') from (`user_beds` `x` join `beds` `y` on((`x`.`id_bed` = `y`.`id_bed`))) where (`x`.`id_user` = `a`.`id_user`)) AS `id_beds`,(select group_concat(`y`.`staff_group` order by `y`.`staff_group` ASC separator ',') from (`user_staff_groups` `x` join `staff_groups` `y` on((`x`.`id_staff_group` = `y`.`id_staff_group`))) where (`x`.`id_user` = `a`.`id_user`)) AS `staff_groups`,(select group_concat(`x`.`id_staff_group` order by `x`.`id_staff_group` ASC separator ',') from (`user_staff_groups` `x` join `staff_groups` `y` on((`x`.`id_staff_group` = `y`.`id_staff_group`))) where (`x`.`id_user` = `a`.`id_user`)) AS `id_staff_groups`,(select group_concat(`x`.`id_event_type` order by `x`.`id_event_type` ASC separator ',') from (`user_event_types` `x` join `event_types` `y` on((`x`.`id_event_type` = `y`.`id_event_type`))) where (`x`.`id_user` = `a`.`id_user`)) AS `id_event_types` from (`users` `a` join `user_rights` `b` on((`a`.`id_user_rights` = `b`.`id_user_rights`)));

# -- centrak: bar code scanner
INSERT INTO `centrak_monitor_types` (`id_centrak_monitor_type`, `centrak_monitor_type`) VALUES (6, 'LEITOR CADASTRO');
INSERT INTO `centrak_monitor_types` (`id_centrak_monitor_type`, `centrak_monitor_type`) VALUES (7, 'LEITOR BAIXA');

# -- surgeon panel
ALTER TABLE `surgeries` 
ADD COLUMN `surgeon_panel_ready` BIT NOT NULL DEFAULT 0 AFTER `id_centrak_tag`;

# -- MV: multitone.transferencias
ALTER TABLE `surgeries` 
ADD COLUMN `tag_checkin_date` BIGINT NULL AFTER `surgeon_panel_ready`,
ADD COLUMN `tag_room_date` BIGINT NULL AFTER `tag_checkin_date`,
ADD COLUMN `tag_ar_date` BIGINT NULL AFTER `tag_room_date`,
ADD COLUMN `tag_checkout_date` BIGINT NULL AFTER `tag_ar_date`;

# -- CENTRAK: tag out of range
INSERT INTO alarm_types (id_alarm_type, alarm_type) VALUES (31, 'Centrak: tag fora de área');
ALTER TABLE centrak_monitors ADD COLUMN out_of_range BIT NOT NULL DEFAULT 0 AFTER monitor;
DROP VIEW view_bed_centrak_monitors;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_bed_centrak_monitors` AS select `a`.`id_bed_centrak_monitor` AS `id_bed_centrak_monitor`,`a`.`id_bed` AS `id_bed`,`a`.`id_centrak_monitor` AS `id_centrak_monitor`,`b`.`id_centrak_monitor_type` AS `id_centrak_monitor_type`,`b`.`centrak_monitor` AS `centrak_monitor`,`b`.`monitor` AS `monitor`,`b`.`out_of_range` AS `out_of_range`,`c`.`building` AS `building`,`c`.`wing` AS `wing`,`c`.`room` AS `room`,`c`.`bed` AS `bed`,`c`.`beds` AS `beds` from ((`bed_centrak_monitors` `a` join `centrak_monitors` `b` on((`a`.`id_centrak_monitor` = `b`.`id_centrak_monitor`))) join `view_beds` `c` on((`a`.`id_bed` = `c`.`id_bed`)));

# -- Rede Ímpar: Registro de limpezas
CREATE TABLE `mv_limpezas` (
  `CD_ATENDIMENTO` int(11) NOT NULL,
  `CD_LEITO` int(11) NULL,
  `DS_RESUMO` varchar(64) NULL,
  `CD_MULTI_EMPRESA` int(11) NOT NULL DEFAULT '2',
  `CD_TIPO_LIMPEZA` int(11) NOT NULL DEFAULT '1',
  `DS_TIPO_LIMPEZA` varchar(45) NOT NULL DEFAULT 'TERMINAL',
  `CD_SOLIC_LIMPEZA` int(11) DEFAULT NULL,
  `DT_ALTA_HOSPITALAR` bigint(20) DEFAULT NULL,
  `DT_SOLICITACAO_LIMPEZA` bigint(20) DEFAULT NULL,
  `DT_FIM_AG_HIGIENIZA` bigint(20) DEFAULT NULL,
  `DT_INI_ROUPARIA` bigint(20) DEFAULT NULL,
  `DT_FIM_ROUPARIA` bigint(20) DEFAULT NULL,
  `DT_INI_HIGIENIZA` bigint(20) DEFAULT NULL,
  `DT_FIM_HIGIENIZA` bigint(20) DEFAULT NULL,
  `DT_INI_POS_HIGIENIZA` bigint(20) DEFAULT NULL,
  `DT_REALIZADO` bigint(20) DEFAULT NULL,
  PRIMARY KEY (`CD_ATENDIMENTO`)
);

CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_mv_limpezas` AS select `l`.`CD_ATENDIMENTO` AS `CD_ATENDIMENTO`,`l`.`CD_LEITO` AS `CD_LEITO`,`l`.`DS_RESUMO` AS `DS_RESUMO`,`l`.`CD_MULTI_EMPRESA` AS `CD_MULTI_EMPRESA`,`l`.`CD_TIPO_LIMPEZA` AS `CD_TIPO_LIMPEZA`,`l`.`DS_TIPO_LIMPEZA` AS `DS_TIPO_LIMPEZA`,from_unixtime((`l`.`DT_ALTA_HOSPITALAR` / 1000)) AS `DT_ALTA_HOSPITALAR`,from_unixtime((`l`.`DT_SOLICITACAO_LIMPEZA` / 1000)) AS `DT_SOLICITACAO_LIMPEZA`,from_unixtime((`l`.`DT_INI_HIGIENIZA` / 1000)) AS `DT_INI_HIGIENIZA`,from_unixtime((`l`.`DT_FIM_HIGIENIZA` / 1000)) AS `DT_FIM_HIGIENIZA`,from_unixtime((`l`.`DT_INI_POS_HIGIENIZA` / 1000)) AS `DT_INI_POS_HIGIENIZA`,from_unixtime((`l`.`DT_REALIZADO` / 1000)) AS `DT_REALIZADO`,(((`l`.`DT_SOLICITACAO_LIMPEZA` - `l`.`DT_ALTA_HOSPITALAR`) / 1000) DIV 1) AS `TEMPO_AG_ALTA`,(((`l`.`DT_INI_HIGIENIZA` - `l`.`DT_SOLICITACAO_LIMPEZA`) / 1000) DIV 1) AS `TEMPO_AG_HIG`,(((`l`.`DT_FIM_HIGIENIZA` - `l`.`DT_INI_HIGIENIZA`) / 1000) DIV 1) AS `TEMPO_HIG`,(((`l`.`DT_INI_POS_HIGIENIZA` - `l`.`DT_FIM_HIGIENIZA`) / 1000) DIV 1) AS `TEMPO_AG_POS`,(((`l`.`DT_REALIZADO` - `l`.`DT_INI_POS_HIGIENIZA`) / 1000) DIV 1) AS `TEMPO_POS` from `mv_limpezas` `l` where (`l`.`DT_INI_HIGIENIZA` is not null);

DELIMITER $$
CREATE DEFINER=`root`@`localhost` PROCEDURE `logLimpezaMV`(cdatend INT, cdleito INT, dsleito VARCHAR(45), campo VARCHAR(45), cancelReason VARCHAR(64), t0 BIGINT, t1 BIGINT)
BEGIN
	SET @version = 2;
    
	SELECT COUNT(*) INTO @c FROM mv_limpezas WHERE CD_ATENDIMENTO=cdatend;
    IF @c = 0 THEN
		INSERT INTO mv_limpezas(CD_ATENDIMENTO, CD_LEITO, DS_RESUMO) VALUES (cdatend, cdleito, dsleito);
    END IF;
    
	IF @version = 1 THEN
		IF campo = 'DT_SOLICITACAO_LIMPEZA' THEN
			IF ISNULL(cancelReason) OR cancelReason = 'TIMEOUT' THEN
				UPDATE mv_limpezas SET DT_SOLICITACAO_LIMPEZA=t0
				WHERE CD_ATENDIMENTO=cdatend
				AND DT_SOLICITACAO_LIMPEZA IS NULL;
			ELSE
				DELETE FROM mv_limpezas
				WHERE CD_ATENDIMENTO=cdatend
				AND DT_SOLICITACAO_LIMPEZA=t0;
			END IF;
		ELSEIF campo = 'DT_INI_HIGIENIZA' THEN
			IF ISNULL(cancelReason) THEN                
				UPDATE mv_limpezas SET DT_INI_HIGIENIZA=t0
				WHERE CD_ATENDIMENTO=cdatend
				AND t0 > DT_SOLICITACAO_LIMPEZA
				AND DT_INI_HIGIENIZA IS NULL;
			ELSE
				UPDATE mv_limpezas SET DT_INI_HIGIENIZA=NULL
				WHERE CD_ATENDIMENTO=cdatend
				AND DT_INI_HIGIENIZA=t0;
			END IF;
		ELSEIF campo = 'DT_FIM_HIGIENIZA' AND ISNULL(cancelReason) THEN
			UPDATE mv_limpezas SET DT_FIM_HIGIENIZA=t1
			WHERE CD_ATENDIMENTO=cdatend
			AND t1 > DT_INI_HIGIENIZA
			AND (DT_FIM_HIGIENIZA IS NULL OR t1 > DT_FIM_HIGIENIZA);
		ELSEIF campo = 'DT_INI_POS_HIGIENIZA' THEN
			IF ISNULL(cancelReason) THEN 
				UPDATE mv_limpezas SET DT_INI_POS_HIGIENIZA=t0
				WHERE CD_ATENDIMENTO=cdatend
				AND t0 > DT_FIM_HIGIENIZA
				AND (DT_INI_POS_HIGIENIZA IS NULL OR t0 > DT_INI_POS_HIGIENIZA);
			ELSE
				UPDATE mv_limpezas SET DT_INI_POS_HIGIENIZA=NULL
				WHERE CD_ATENDIMENTO=cdatend
				AND DT_INI_POS_HIGIENIZA=t0;
			END IF;
		ELSEIF campo = 'DT_REALIZADO' AND ISNULL(cancelReason) THEN
			UPDATE mv_limpezas SET DT_REALIZADO=t1
			WHERE CD_ATENDIMENTO=cdatend
			AND t1 > DT_INI_POS_HIGIENIZA
			AND (DT_REALIZADO IS NULL OR t1 > DT_REALIZADO);
		END IF;
    ELSE
		IF campo = 'DT_ALTA_HOSPITALAR' THEN
			IF ISNULL(cancelReason) OR cancelReason = 'TIMEOUT' THEN
				UPDATE mv_limpezas SET DT_ALTA_HOSPITALAR=t0
				WHERE CD_ATENDIMENTO=cdatend
				AND DT_ALTA_HOSPITALAR IS NULL;
			ELSE
				DELETE FROM mv_limpezas 
				WHERE CD_ATENDIMENTO=cdatend
				AND DT_ALTA_HOSPITALAR=t0;
			END IF;
		ELSEIF campo = 'DT_SOLICITACAO_LIMPEZA' THEN
			IF ISNULL(cancelReason) OR cancelReason = 'TIMEOUT' THEN
				UPDATE mv_limpezas SET DT_SOLICITACAO_LIMPEZA=t0
				WHERE CD_ATENDIMENTO=cdatend
				AND t0 > DT_ALTA_HOSPITALAR
				AND DT_SOLICITACAO_LIMPEZA IS NULL;
			ELSE
				UPDATE mv_limpezas SET DT_SOLICITACAO_LIMPEZA=NULL
				WHERE CD_ATENDIMENTO=cdatend
				AND DT_SOLICITACAO_LIMPEZA=t0;
			END IF;
		ELSEIF campo = 'DT_INI_HIGIENIZA' THEN
			IF ISNULL(cancelReason) THEN
				UPDATE mv_limpezas SET DT_SOLICITACAO_LIMPEZA=DT_ALTA_HOSPITALAR
                WHERE DT_SOLICITACAO_LIMPEZA IS NULL
                AND t0 > DT_ALTA_HOSPITALAR;
            
				UPDATE mv_limpezas SET DT_INI_HIGIENIZA=t0
				WHERE CD_ATENDIMENTO=cdatend
				AND t0 > DT_SOLICITACAO_LIMPEZA
				AND DT_INI_HIGIENIZA IS NULL;
			ELSE
				UPDATE mv_limpezas SET DT_INI_HIGIENIZA=NULL
				WHERE CD_ATENDIMENTO=cdatend
				AND DT_INI_HIGIENIZA=t0;
			END IF;
		ELSEIF campo = 'DT_FIM_HIGIENIZA' AND ISNULL(cancelReason) THEN
			UPDATE mv_limpezas SET DT_FIM_HIGIENIZA=t1
			WHERE CD_ATENDIMENTO=cdatend
			AND t1 >= DT_INI_HIGIENIZA
			AND (DT_FIM_HIGIENIZA IS NULL OR t1 >= DT_FIM_HIGIENIZA);
		ELSEIF campo = 'DT_INI_POS_HIGIENIZA' THEN
			IF ISNULL(cancelReason) THEN 
				UPDATE mv_limpezas SET DT_INI_POS_HIGIENIZA=t0
				WHERE CD_ATENDIMENTO=cdatend
				AND t0 > DT_FIM_HIGIENIZA
				AND (DT_INI_POS_HIGIENIZA IS NULL OR t0 > DT_INI_POS_HIGIENIZA);
			ELSE
				UPDATE mv_limpezas SET DT_INI_POS_HIGIENIZA=NULL
				WHERE CD_ATENDIMENTO=cdatend
				AND DT_INI_POS_HIGIENIZA=t0;
			END IF;
		ELSEIF campo = 'DT_REALIZADO' AND ISNULL(cancelReason) THEN
			UPDATE mv_limpezas SET DT_REALIZADO=t1
			WHERE CD_ATENDIMENTO=cdatend
			AND t1 > DT_INI_POS_HIGIENIZA
			AND (DT_REALIZADO IS NULL OR t1 > DT_REALIZADO);
		ELSEIF campo = 'VAGO/LIMPO' THEN
			UPDATE mv_limpezas SET DT_INI_POS_HIGIENIZA=t0, DT_REALIZADO=t0
			WHERE CD_ATENDIMENTO=cdatend
			AND t0 > DT_FIM_HIGIENIZA
			AND DT_INI_POS_HIGIENIZA IS NULL;
		END IF;
    END IF;
	
END$$
DELIMITER ;

# -- prioridade no giro
ALTER TABLE `surgeries` 
ADD COLUMN `priority_cleaning` BIT NULL DEFAULT 0 AFTER `tag_checkout_date`;

ALTER TABLE `events` 
ADD COLUMN `id_surgery` INT NULL AFTER `rauland_call`,
ADD INDEX `fk_events_surgeries_idx` (`id_surgery` ASC);
ALTER TABLE `events` 
ADD CONSTRAINT `fk_events_surgeries`
  FOREIGN KEY (`id_surgery`)
  REFERENCES `surgeries` (`id_surgery`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;

# -- correção eventos RFID
UPDATE `events` SET t1=t2 WHERE t0_event_source=8 AND t1 IS NULL;
UPDATE `events` SET t1=t2 WHERE t2_event_source=8 AND t1 IS NULL;
# -- adição de colunas para relatório de atendimentos via cartões
DROP VIEW view_attendances;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_attendances` AS select `a`.`id_attendance` AS `id_attendance`,`a`.`id_event` AS `id_event`,`a`.`id_exit_reason` AS `id_exit_reason`,`a`.`id_staff_member` AS `id_staff_member`,`a`.`card` AS `card`,`a`.`staff_member` AS `staff_member`,`a`.`enter_epoch` AS `enter_epoch`,`a`.`exit_epoch` AS `exit_epoch`,(((`a`.`exit_epoch` - `a`.`enter_epoch`) / 1000) DIV 1) AS `elapsed`,sec_to_time(floor(((`a`.`exit_epoch` - `a`.`enter_epoch`) / 1000))) AS `elapsed_fmt`,date_format(from_unixtime((`a`.`exit_epoch` / 1000)),'%d/%m/%Y %H:%i:%s') AS `exit_date`,date_format(from_unixtime((`a`.`enter_epoch` / 1000)),'%d/%m/%Y %H:%i:%s') AS `enter_date`,`c`.`id_event_type` AS `id_event_type`,`c`.`event_type` AS `event_type`,`d`.`id_wing` AS `id_wing`,`d`.`id_building` AS `id_building`,`d`.`building` AS `building`,`d`.`wing` AS `wing`,`d`.`room` AS `room`,`d`.`bed` AS `bed`,`e`.`exit_reason` AS `exit_reason`,`f`.`id_event_category` AS `id_event_category`,`f`.`event_category` AS `event_category`,`a`.`id_badge` AS `id_badge`,`g`.`badge` AS `badge`,`g`.`badge_name` AS `badge_name`,`vsg`.`id_groups` AS `id_groups`,`vsg`.`groups` AS `groups` from (((((((`attendances` `a` join `events` `b` on((`a`.`id_event` = `b`.`id_event`))) join `event_types` `c` on((`b`.`id_event_type` = `c`.`id_event_type`))) join `view_beds` `d` on((`b`.`id_bed` = `d`.`id_bed`))) join `exit_reasons` `e` on((`a`.`id_exit_reason` = `e`.`id_exit_reason`))) join `event_categories` `f` on((`c`.`id_event_category` = `f`.`id_event_category`))) left join `badges` `g` on((`a`.`id_badge` = `g`.`id_badge`))) left join `view_staff_members` `vsg` on((`a`.`id_staff_member` = `vsg`.`id_staff_member`)));

# -- acumular grupo de tipo de transporte / agente em login_data
CREATE TABLE `transport_type_classes` (
  `id_transport_type_class` int(11) NOT NULL AUTO_INCREMENT,
  `transport_type_class` varchar(45) NOT NULL,
  PRIMARY KEY (`id_transport_type_class`),
  UNIQUE KEY `transport_type_classes_UNIQUE` (`transport_type_class`)
);
INSERT INTO transport_type_classes (transport_type_class) VALUES ('MACA'),('CADEIRA');

ALTER TABLE `transport_types` 
ADD COLUMN `id_transport_type_class` INT NULL AFTER `patient`,
ADD INDEX `fk_transport_types_1_idx` (`id_transport_type_class` ASC);
ALTER TABLE `transport_types` 
ADD CONSTRAINT `fk_transport_types_1`
  FOREIGN KEY (`id_transport_type_class`)
  REFERENCES `transport_type_classes` (`id_transport_type_class`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;

# -- transporte: HIS ID opcional
ALTER TABLE `transports` 
CHANGE COLUMN `id_patient` `id_patient` VARCHAR(45) NULL ;

# -- relatórios NOC incorporados ao sistema
DROP VIEW view_events;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_events` AS select `a`.`id_event` AS `id_event`,`d`.`event_category` AS `event_category`,`d`.`id_event_category` AS `id_event_category`,`a`.`id_event_type` AS `id_event_type`,`a`.`id_bed` AS `id_bed`,`a`.`t0` AS `t0`,`es0`.`event_source` AS `t0_event_source`,`a`.`t0_event_source` AS `id_t0_event_source`,`a`.`t0_event_data` AS `t0_event_data`,`a`.`t1` AS `t1`,`es1`.`event_source` AS `t1_event_source`,`a`.`t1_event_source` AS `id_t1_event_source`,`a`.`t1_event_data` AS `t1_event_data`,`a`.`t2` AS `t2`,`es2`.`event_source` AS `t2_event_source`,`a`.`t2_event_source` AS `id_t2_event_source`,`a`.`t2_event_data` AS `t2_event_data`,`es3`.`event_source` AS `t3_event_source`,`a`.`t3` AS `t3`,`a`.`t3_event_source` AS `id_t3_event_source`,`a`.`t3_event_data` AS `t3_event_data`,`a`.`cancel_reason` AS `cancel_reason`,`a`.`remarks` AS `remarks`,`b`.`event_type` AS `event_type`,`b`.`background` AS `background`,`c`.`id_building` AS `id_building`,`c`.`building` AS `building`,`c`.`id_wing` AS `id_wing`,`c`.`wing` AS `wing`,`c`.`id_room` AS `id_room`,`c`.`room` AS `room`,`c`.`bed` AS `bed`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y') AS `t0_day`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`a`.`t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t1_date`,date_format(from_unixtime((`a`.`t2` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t2_date`,date_format(from_unixtime((`a`.`t3` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t3_date`,`a`.`accept_time` AS `accept_time`,`a`.`response_time` AS `response_time`,`a`.`activity_time` AS `activity_time`,`a`.`total_time` AS `total_time`,concat('',sec_to_time(`a`.`accept_time`)) AS `accept`,concat('',sec_to_time(`a`.`response_time`)) AS `response`,concat('',sec_to_time(`a`.`activity_time`)) AS `activity`,concat('',sec_to_time(`a`.`total_time`)) AS `total`,`a`.`handset_attendances` AS `handset_attendances`,`a`.`card_attendances` AS `card_attendances`,`c`.`id_mv_bed` AS `id_mv_bed`,cast(if((`s`.`id_mv` = ''),NULL,`s`.`id_mv`) as unsigned) AS `id_mv`,cast(if((`s`.`last_id_mv` = ''),NULL,`s`.`last_id_mv`) as unsigned) AS `last_id_mv` from ((((((((`events` `a` join `event_types` `b` on((`a`.`id_event_type` = `b`.`id_event_type`))) join `view_beds` `c` on((`a`.`id_bed` = `c`.`id_bed`))) join `event_categories` `d` on((`b`.`id_event_category` = `d`.`id_event_category`))) join `event_sources` `es0` on((`a`.`t0_event_source` = `es0`.`id_event_source`))) left join `event_sources` `es1` on((`a`.`t1_event_source` = `es1`.`id_event_source`))) left join `event_sources` `es2` on((`a`.`t2_event_source` = `es2`.`id_event_source`))) left join `event_sources` `es3` on((`a`.`t3_event_source` = `es3`.`id_event_source`))) left join `services` `s` on((`a`.`id_service` = `s`.`id_service`)));

DROP TABLE IF EXISTS mv_limpezas;
CREATE TABLE `mv_limpezas` (
  `CD_ATENDIMENTO` int(11) NOT NULL,
  `CD_LEITO` int(11) NULL,
  `DS_RESUMO` varchar(64) NULL,
  `CD_MULTI_EMPRESA` int(11) NOT NULL DEFAULT '2',
  `CD_TIPO_LIMPEZA` int(11) NOT NULL DEFAULT '1',
  `DS_TIPO_LIMPEZA` varchar(45) NOT NULL DEFAULT 'TERMINAL',
  `CD_SOLIC_LIMPEZA` int(11) DEFAULT NULL,
  `DT_ALTA_HOSPITALAR` bigint(20) DEFAULT NULL,
  `DT_SOLICITACAO_LIMPEZA` bigint(20) DEFAULT NULL,
  `DT_FIM_AG_HIGIENIZA` bigint(20) DEFAULT NULL,
  `DT_INI_ROUPARIA` bigint(20) DEFAULT NULL,
  `DT_FIM_ROUPARIA` bigint(20) DEFAULT NULL,
  `DT_INI_HIGIENIZA` bigint(20) DEFAULT NULL,
  `DT_FIM_HIGIENIZA` bigint(20) DEFAULT NULL,
  `DT_INI_POS_HIGIENIZA` bigint(20) DEFAULT NULL,
  `DT_REALIZADO` bigint(20) DEFAULT NULL,
  PRIMARY KEY (`CD_ATENDIMENTO`)
);

DROP VIEW IF EXISTS view_mv_limpezas;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_mv_limpezas` AS select `l`.`CD_ATENDIMENTO` AS `CD_ATENDIMENTO`,`l`.`CD_LEITO` AS `CD_LEITO`,`l`.`DS_RESUMO` AS `DS_RESUMO`,`l`.`CD_MULTI_EMPRESA` AS `CD_MULTI_EMPRESA`,`l`.`CD_TIPO_LIMPEZA` AS `CD_TIPO_LIMPEZA`,`l`.`DS_TIPO_LIMPEZA` AS `DS_TIPO_LIMPEZA`,from_unixtime((`l`.`DT_ALTA_HOSPITALAR` / 1000)) AS `DT_ALTA_HOSPITALAR`,from_unixtime((`l`.`DT_SOLICITACAO_LIMPEZA` / 1000)) AS `DT_SOLICITACAO_LIMPEZA`,from_unixtime((`l`.`DT_INI_HIGIENIZA` / 1000)) AS `DT_INI_HIGIENIZA`,from_unixtime((`l`.`DT_FIM_HIGIENIZA` / 1000)) AS `DT_FIM_HIGIENIZA`,from_unixtime((`l`.`DT_INI_POS_HIGIENIZA` / 1000)) AS `DT_INI_POS_HIGIENIZA`,from_unixtime((`l`.`DT_REALIZADO` / 1000)) AS `DT_REALIZADO`,(((`l`.`DT_SOLICITACAO_LIMPEZA` - `l`.`DT_ALTA_HOSPITALAR`) / 1000) DIV 1) AS `TEMPO_AG_ALTA`,(((`l`.`DT_INI_HIGIENIZA` - `l`.`DT_SOLICITACAO_LIMPEZA`) / 1000) DIV 1) AS `TEMPO_AG_HIG`,(((`l`.`DT_FIM_HIGIENIZA` - `l`.`DT_INI_HIGIENIZA`) / 1000) DIV 1) AS `TEMPO_HIG`,(((`l`.`DT_INI_POS_HIGIENIZA` - `l`.`DT_FIM_HIGIENIZA`) / 1000) DIV 1) AS `TEMPO_AG_POS`,(((`l`.`DT_REALIZADO` - `l`.`DT_INI_POS_HIGIENIZA`) / 1000) DIV 1) AS `TEMPO_POS` from `mv_limpezas` `l` where (`l`.`DT_INI_HIGIENIZA` is not null);

DROP PROCEDURE IF EXISTS logLimpezaMV;
DELIMITER $$
CREATE DEFINER=`root`@`localhost` PROCEDURE `logLimpezaMV`(cdatend INT, cdleito INT, dsleito VARCHAR(45), campo VARCHAR(45), cancelReason VARCHAR(64), t0 BIGINT, t1 BIGINT)
BEGIN
	SET @version = 2;
    
    IF @version = 2 AND campo = 'DT_ALTA_HOSPITALAR' AND (ISNULL(cancelReason) OR cancelReason='TIMEOUT') THEN
		DELETE FROM mv_limpezas WHERE CD_ATENDIMENTO=cdatend;
    END IF;

	SELECT COUNT(*) INTO @c FROM mv_limpezas WHERE CD_ATENDIMENTO=cdatend;
    
    IF @c = 0 THEN
		INSERT INTO mv_limpezas(CD_ATENDIMENTO, CD_LEITO, DS_RESUMO) VALUES (cdatend, cdleito, dsleito);
    END IF;
    
	IF @version = 1 THEN
		IF campo = 'DT_SOLICITACAO_LIMPEZA' THEN
			IF ISNULL(cancelReason) OR cancelReason = 'TIMEOUT' THEN
				UPDATE mv_limpezas SET DT_SOLICITACAO_LIMPEZA=t0
				WHERE CD_ATENDIMENTO=cdatend AND CD_LEITO=cdleito
				AND DT_SOLICITACAO_LIMPEZA IS NULL;
			ELSE
				DELETE FROM mv_limpezas
				WHERE CD_ATENDIMENTO=cdatend AND CD_LEITO=cdleito
				AND DT_SOLICITACAO_LIMPEZA=t0;
			END IF;
		ELSEIF campo = 'DT_INI_HIGIENIZA' THEN
			IF ISNULL(cancelReason) THEN                
				UPDATE mv_limpezas SET DT_INI_HIGIENIZA=t0
				WHERE CD_ATENDIMENTO=cdatend AND CD_LEITO=cdleito
				AND t0 > DT_SOLICITACAO_LIMPEZA
				AND DT_INI_HIGIENIZA IS NULL;
			ELSE
				UPDATE mv_limpezas SET DT_INI_HIGIENIZA=NULL
				WHERE CD_ATENDIMENTO=cdatend AND CD_LEITO=cdleito
				AND DT_INI_HIGIENIZA=t0;
			END IF;
		ELSEIF campo = 'DT_FIM_HIGIENIZA' AND ISNULL(cancelReason) THEN
			UPDATE mv_limpezas SET DT_FIM_HIGIENIZA=t1
			WHERE CD_ATENDIMENTO=cdatend AND CD_LEITO=cdleito
			AND t1 > DT_INI_HIGIENIZA
			AND (DT_FIM_HIGIENIZA IS NULL OR t1 > DT_FIM_HIGIENIZA);
		ELSEIF campo = 'DT_INI_POS_HIGIENIZA' THEN
			IF ISNULL(cancelReason) THEN 
				UPDATE mv_limpezas SET DT_INI_POS_HIGIENIZA=t0
				WHERE CD_ATENDIMENTO=cdatend AND CD_LEITO=cdleito
				AND t0 > DT_FIM_HIGIENIZA
				AND (DT_INI_POS_HIGIENIZA IS NULL OR t0 > DT_INI_POS_HIGIENIZA);
			ELSE
				UPDATE mv_limpezas SET DT_INI_POS_HIGIENIZA=NULL
				WHERE CD_ATENDIMENTO=cdatend AND CD_LEITO=cdleito
				AND DT_INI_POS_HIGIENIZA=t0;
			END IF;
		ELSEIF campo = 'DT_REALIZADO' AND ISNULL(cancelReason) THEN
			UPDATE mv_limpezas SET DT_REALIZADO=t1
			WHERE CD_ATENDIMENTO=cdatend AND CD_LEITO=cdleito
			AND t1 > DT_INI_POS_HIGIENIZA
			AND (DT_REALIZADO IS NULL OR t1 > DT_REALIZADO);
		END IF;
    ELSE
		IF campo = 'DT_ALTA_HOSPITALAR' THEN
			IF ISNULL(cancelReason) OR cancelReason = 'TIMEOUT' THEN
				UPDATE mv_limpezas SET DT_ALTA_HOSPITALAR=t0
				WHERE CD_ATENDIMENTO=cdatend AND CD_LEITO=cdleito
				AND DT_ALTA_HOSPITALAR IS NULL;
			ELSE
				DELETE FROM mv_limpezas 
				WHERE CD_ATENDIMENTO=cdatend AND CD_LEITO=cdleito
				AND DT_ALTA_HOSPITALAR=t0;
			END IF;
		ELSEIF campo = 'DT_SOLICITACAO_LIMPEZA' THEN
			IF ISNULL(cancelReason) OR cancelReason = 'TIMEOUT' THEN
				UPDATE mv_limpezas SET DT_SOLICITACAO_LIMPEZA=t0
				WHERE CD_ATENDIMENTO=cdatend AND CD_LEITO=cdleito
				AND t0 > DT_ALTA_HOSPITALAR
				AND DT_SOLICITACAO_LIMPEZA IS NULL;
			ELSE
				UPDATE mv_limpezas SET DT_SOLICITACAO_LIMPEZA=NULL
				WHERE CD_ATENDIMENTO=cdatend AND CD_LEITO=cdleito
				AND DT_SOLICITACAO_LIMPEZA=t0;
			END IF;
		ELSEIF campo = 'DT_INI_HIGIENIZA' THEN
			IF ISNULL(cancelReason) THEN
   				UPDATE mv_limpezas SET DT_SOLICITACAO_LIMPEZA=DT_ALTA_HOSPITALAR
                WHERE CD_ATENDIMENTO=cdatend AND CD_LEITO=cdleito
                AND DT_SOLICITACAO_LIMPEZA IS NULL
                AND t0 > DT_ALTA_HOSPITALAR;

				UPDATE mv_limpezas SET DT_INI_HIGIENIZA=t0
				WHERE CD_ATENDIMENTO=cdatend AND CD_LEITO=cdleito
				AND t0 > DT_SOLICITACAO_LIMPEZA
				AND DT_INI_HIGIENIZA IS NULL;
			ELSE
				UPDATE mv_limpezas SET DT_INI_HIGIENIZA=NULL
				WHERE CD_ATENDIMENTO=cdatend AND CD_LEITO=cdleito
				AND DT_INI_HIGIENIZA=t0;
			END IF;
		ELSEIF campo = 'DT_FIM_HIGIENIZA' AND ISNULL(cancelReason) THEN
			UPDATE mv_limpezas SET DT_FIM_HIGIENIZA=t1
			WHERE CD_ATENDIMENTO=cdatend AND CD_LEITO=cdleito
			AND t1 > DT_INI_HIGIENIZA
			AND (DT_FIM_HIGIENIZA IS NULL OR (DT_REALIZADO IS NULL AND t1 > DT_FIM_HIGIENIZA));
		ELSEIF campo = 'DT_INI_POS_HIGIENIZA' THEN
			IF ISNULL(cancelReason) THEN 
				UPDATE mv_limpezas SET DT_INI_POS_HIGIENIZA=t0
				WHERE CD_ATENDIMENTO=cdatend AND CD_LEITO=cdleito
				AND t0 > DT_FIM_HIGIENIZA
				AND (DT_INI_POS_HIGIENIZA IS NULL OR (DT_REALIZADO IS NULL AND t0 > DT_INI_POS_HIGIENIZA));
			ELSE
				UPDATE mv_limpezas SET DT_INI_POS_HIGIENIZA=NULL
				WHERE CD_ATENDIMENTO=cdatend AND CD_LEITO=cdleito
				AND DT_INI_POS_HIGIENIZA=t0;
			END IF;
		ELSEIF campo = 'DT_REALIZADO' AND ISNULL(cancelReason) THEN
			UPDATE mv_limpezas SET DT_REALIZADO=t1
			WHERE CD_ATENDIMENTO=cdatend AND CD_LEITO=cdleito
			AND t1 > DT_INI_POS_HIGIENIZA
			AND (DT_REALIZADO IS NULL OR t1 > DT_REALIZADO);
		END IF;
    END IF;
	
END$$
DELIMITER ;

CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_noc` AS select `l`.`CD_ATENDIMENTO` AS `cd_atendimento`,`l`.`CD_LEITO` AS `cd_leito`,`l`.`DT_ALTA_HOSPITALAR` AS `ah`,date_format(from_unixtime((`l`.`DT_ALTA_HOSPITALAR` / 1000)),'%d/%m/%Y %H:%i:%s') AS `ah_date`,`l`.`DT_SOLICITACAO_LIMPEZA` AS `ph`,date_format(from_unixtime((`l`.`DT_SOLICITACAO_LIMPEZA` / 1000)),'%d/%m/%Y %H:%i:%s') AS `ph_date`,`l`.`DT_INI_HIGIENIZA` AS `l0`,date_format(from_unixtime((`l`.`DT_INI_HIGIENIZA` / 1000)),'%d/%m/%Y %H:%i:%s') AS `l0_date`,`l`.`DT_FIM_HIGIENIZA` AS `l1`,date_format(from_unixtime((`l`.`DT_FIM_HIGIENIZA` / 1000)),'%d/%m/%Y %H:%i:%s') AS `l1_date`,`l`.`DT_INI_POS_HIGIENIZA` AS `p0`,date_format(from_unixtime((`l`.`DT_INI_POS_HIGIENIZA` / 1000)),'%d/%m/%Y %H:%i:%s') AS `p0_date`,`l`.`DT_REALIZADO` AS `p1`,date_format(from_unixtime((`l`.`DT_REALIZADO` / 1000)),'%d/%m/%Y %H:%i:%s') AS `p1_date`,(((`l`.`DT_SOLICITACAO_LIMPEZA` - `l`.`DT_ALTA_HOSPITALAR`) / 1000) DIV 1) AS `ag_ah`,(((`l`.`DT_INI_HIGIENIZA` - `l`.`DT_SOLICITACAO_LIMPEZA`) / 1000) DIV 1) AS `ag_l`,(((`l`.`DT_FIM_HIGIENIZA` - `l`.`DT_INI_HIGIENIZA`) / 1000) DIV 1) AS `l`,(((`l`.`DT_INI_POS_HIGIENIZA` - `l`.`DT_FIM_HIGIENIZA`) / 1000) DIV 1) AS `ag_p`,(((`l`.`DT_REALIZADO` - `l`.`DT_INI_POS_HIGIENIZA`) / 1000) DIV 1) AS `p`,(((`l`.`DT_REALIZADO` - `l`.`DT_ALTA_HOSPITALAR`) / 1000) DIV 1) AS `t`,`b`.`id_building` AS `id_building`,`b`.`building` AS `building`,`b`.`id_wing` AS `id_wing`,`b`.`wing` AS `wing`,`b`.`id_room` AS `id_room`,`b`.`room` AS `room`,`b`.`id_bed` AS `id_bed`,`b`.`bed` AS `bed` from (`mv_limpezas` `l` left join `view_beds` `b` on((`l`.`CD_LEITO` = `b`.`id_mv_bed`))) where (`l`.`DT_INI_HIGIENIZA` is not null);
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_noc_avg` AS select date_format(from_unixtime((`mv_limpezas`.`DT_ALTA_HOSPITALAR` / 1000)),'%Y-%m') AS `ah`,avg((((`mv_limpezas`.`DT_SOLICITACAO_LIMPEZA` - `mv_limpezas`.`DT_ALTA_HOSPITALAR`) / 1000) DIV 1)) AS `ag_ah`,concat('',sec_to_time(avg((((`mv_limpezas`.`DT_SOLICITACAO_LIMPEZA` - `mv_limpezas`.`DT_ALTA_HOSPITALAR`) / 1000) DIV 1)))) AS `ag_ah_time`,avg((((`mv_limpezas`.`DT_INI_HIGIENIZA` - `mv_limpezas`.`DT_SOLICITACAO_LIMPEZA`) / 1000) DIV 1)) AS `ag_l`,concat('',sec_to_time(avg((((`mv_limpezas`.`DT_INI_HIGIENIZA` - `mv_limpezas`.`DT_SOLICITACAO_LIMPEZA`) / 1000) DIV 1)))) AS `ag_l_time`,avg((((`mv_limpezas`.`DT_FIM_HIGIENIZA` - `mv_limpezas`.`DT_INI_HIGIENIZA`) / 1000) DIV 1)) AS `l`,concat('',sec_to_time(avg((((`mv_limpezas`.`DT_FIM_HIGIENIZA` - `mv_limpezas`.`DT_INI_HIGIENIZA`) / 1000) DIV 1)))) AS `l_time`,avg((((`mv_limpezas`.`DT_INI_POS_HIGIENIZA` - `mv_limpezas`.`DT_FIM_HIGIENIZA`) / 1000) DIV 1)) AS `ag_p`,concat('',sec_to_time(avg((((`mv_limpezas`.`DT_INI_POS_HIGIENIZA` - `mv_limpezas`.`DT_FIM_HIGIENIZA`) / 1000) DIV 1)))) AS `ag_p_time`,avg((((`mv_limpezas`.`DT_REALIZADO` - `mv_limpezas`.`DT_INI_POS_HIGIENIZA`) / 1000) DIV 1)) AS `p`,concat('',sec_to_time(avg((((`mv_limpezas`.`DT_REALIZADO` - `mv_limpezas`.`DT_INI_POS_HIGIENIZA`) / 1000) DIV 1)))) AS `p_time`,avg((((`mv_limpezas`.`DT_REALIZADO` - `mv_limpezas`.`DT_ALTA_HOSPITALAR`) / 1000) DIV 1)) AS `t`,concat('',sec_to_time(avg((((`mv_limpezas`.`DT_REALIZADO` - `mv_limpezas`.`DT_ALTA_HOSPITALAR`) / 1000) DIV 1)))) AS `t_time` from `mv_limpezas` where (`mv_limpezas`.`DT_INI_HIGIENIZA` is not null) group by `ah`;

# -- clonar aplicação URA
DELIMITER $$
CREATE DEFINER=`root`@`localhost` FUNCTION `getUniqueAppName`(_vp_app VARCHAR(45)) RETURNS varchar(50) CHARSET latin1
BEGIN

DECLARE test int;
DECLARE uniqueKey varchar(45) DEFAULT _vp_app;
DECLARE uniqueCounter int DEFAULT 0;

testLoop: LOOP
	SELECT COUNT(*) INTO test FROM vp_apps WHERE vp_app=uniqueKey;
	IF test > 0 THEN
		SET uniqueCounter = uniqueCounter + 1;
		SET uniqueKey = CONCAT(_vp_app, '_', uniqueCounter);
		ITERATE testLoop;
	END IF;
	LEAVE testLoop;
END LOOP;

RETURN uniqueKey;

END
$$

DELIMITER ;

# -- CENTRAK Checkout flag
ALTER TABLE `centrak_tag_tracking` 
ADD COLUMN `checkout` BIT NOT NULL DEFAULT 0 AFTER `t1`;
# -- CENTRAK Monitor stats
ALTER TABLE `centrak_monitors` 
ADD COLUMN `lbi` BIT NULL AFTER `out_of_range`,
ADD COLUMN `last_read` BIGINT NULL AFTER `lbi`;

DROP VIEW view_bed_centrak_monitors;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_bed_centrak_monitors` AS select `a`.`id_bed_centrak_monitor` AS `id_bed_centrak_monitor`,`a`.`id_bed` AS `id_bed`,`a`.`id_centrak_monitor` AS `id_centrak_monitor`,`b`.`id_centrak_monitor_type` AS `id_centrak_monitor_type`,`b`.`centrak_monitor` AS `centrak_monitor`,`b`.`monitor` AS `monitor`,`b`.`out_of_range` AS `out_of_range`,`b`.`lbi` AS `lbi`,`b`.`last_read` AS `last_read`,`c`.`building` AS `building`,`c`.`wing` AS `wing`,`c`.`room` AS `room`,`c`.`bed` AS `bed`,`c`.`beds` AS `beds` from ((`bed_centrak_monitors` `a` join `centrak_monitors` `b` on((`a`.`id_centrak_monitor` = `b`.`id_centrak_monitor`))) join `view_beds` `c` on((`a`.`id_bed` = `c`.`id_bed`)));

# -- CENTRAK tag control
CREATE TABLE `centrak_tag_control` (
  `id_centrak_tag_control` int(11) NOT NULL AUTO_INCREMENT,
  `id_centrak_tag_type` int(11) NOT NULL,
  `tag` int(10) unsigned NOT NULL,
  `created` bigint(20) NOT NULL,
  `lbi` bit(1) DEFAULT NULL,
  `last_read` bigint(20) DEFAULT NULL,
  `monitor` int(11) DEFAULT NULL,
  `remarks` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id_centrak_tag_control`),
  KEY `fk_centrak_tag_control_1_idx` (`id_centrak_tag_type`),
  KEY `idx_monitor` (`monitor`),
  CONSTRAINT `fk_centrak_tag_control_1` FOREIGN KEY (`id_centrak_tag_type`) REFERENCES `centrak_tag_types` (`id_centrak_tag_type`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_unicode_ci;

# -- Criar as tags
INSERT INTO centrak_tag_control (id_centrak_tag_type, tag, created)
SELECT a.id_centrak_tag_type, a.tag, b.checkin FROM centrak_tags a
INNER JOIN (SELECT MIN(checkin) AS checkin, tag FROM centrak_tags GROUP BY tag) b ON a.checkin=b.checkin AND a.tag=b.tag
WHERE length(a.tag) >=6;

# -- Espelhar dados no transbordo
DELIMITER $$
CREATE DEFINER=`root`@`localhost` PROCEDURE `updateSurgeryOnMapOrg`(surgeryId int)
me:BEGIN
	SELECT id_original_surgery_map, id_mv into @orgMapId, @aviso FROM surgeries WHERE id_surgery=surgeryId;
    IF @orgMapId IS NULL THEN
		LEAVE me;
	END IF;
    SELECT id_surgery INTO @surgery FROM surgeries WHERE id_surgery_map=@orgMapId AND id_mv=@aviso;
    IF @surgery IS NULL THEN
		LEAVE me;
	END IF;
    
    UPDATE surgeries old, 
    (SELECT * FROM surgeries WHERE id_surgery=id_surgery) cur
    SET 
    old.schedule_start=cur.schedule_start,
    old.schedule_end=cur.schedule_end,
    old.setup_start=cur.setup_start,
    old.setup_end=cur.setup_end,
    old.current_start=cur.current_start,
    old.current_end=cur.current_end,
    old.patient=cur.patient,
    old.id_mv_surgeon=cur.id_mv_surgeon,
    old.surgeon=cur.surgeon,
    old.id_mv_surgery=cur.id_mv_surgery,
    old.surgery=cur.surgery,
    old.remarks=cur.remarks,
    old.report=cur.report,
    old.id_transport=cur.id_transport,
    old.id_patient_delay=cur.id_patient_delay,
    old.id_centrak_tag=cur.id_centrak_tag,
    old.surgeon_panel_ready=cur.surgeon_panel_ready,
    old.tag_checkin_date=cur.tag_checkin_date,
    old.tag_room_date=cur.tag_room_date,
    old.tag_ar_date=cur.tag_ar_date,
    old.tag_checkout_date=cur.tag_checkout_date,
    old.priority_cleaning=cur.priority_cleaning
    WHERE old.id_surgery=@surgery;
    
    UPDATE surgery_surgery_steps old
    INNER JOIN (SELECT * FROM surgery_surgery_steps WHERE id_surgery=surgeryId) cur
    ON old.id_surgery_step=cur.id_surgery_step
    SET 
    old.date_executed=cur.date_executed,
    old.id_event_source=cur.id_event_source,
    old.event_data=cur.event_data
    WHERE old.id_surgery=@surgery;
    
END$$
DELIMITER ;

# -- Grupos nos relatórios de transporte
DROP VIEW view_transports;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_transports` AS select `a`.`id_transport` AS `id_transport`,`a`.`id_patient` AS `id_patient`,`a`.`id_surgery` AS `id_surgery`,`a`.`patient_name` AS `patient_name`,`a`.`requester_name` AS `requester_name`,`b`.`transport_type` AS `transport_type`,`c`.`transport_reason` AS `transport_reason`,`a`.`id_transport_type` AS `id_transport_type`,`a`.`id_transport_reason` AS `id_transport_reason`,`a`.`t0` AS `t0`,`a`.`priority` AS `priority`,`a`.`biohazard` AS `biohazard`,`es0`.`event_source` AS `t0_event_source`,`a`.`t0_event_source` AS `id_t0_event_source`,`a`.`t0_event_data` AS `t0_event_data`,`a`.`t1` AS `t1`,`es1`.`event_source` AS `t1_event_source`,`a`.`t1_event_source` AS `id_t1_event_source`,`a`.`t1_event_data` AS `t1_event_data`,`a`.`t2` AS `t2`,`es2`.`event_source` AS `t2_event_source`,`a`.`t2_event_source` AS `id_t2_event_source`,`a`.`t2_event_data` AS `t2_event_data`,`a`.`t3` AS `t3`,`es3`.`event_source` AS `t3_event_source`,`a`.`t3_event_source` AS `id_t3_event_source`,`a`.`t3_event_data` AS `t3_event_data`,`a`.`t4` AS `t4`,`es4`.`event_source` AS `t4_event_source`,`a`.`t4_event_source` AS `id_t4_event_source`,`a`.`t4_event_data` AS `t4_event_data`,`a`.`cancel_reason` AS `cancel_reason`,`d`.`id_building` AS `id_building0`,`d`.`building` AS `building0`,`d`.`id_wing` AS `id_wing0`,`d`.`wing` AS `wing0`,`d`.`room` AS `room0`,`d`.`bed` AS `bed0`,`d`.`id_sector` AS `id_sector0`,`d`.`sector` AS `sector0`,`e`.`id_building` AS `id_building1`,`e`.`building` AS `building1`,`e`.`id_wing` AS `id_wing1`,`e`.`wing` AS `wing1`,`e`.`room` AS `room1`,`e`.`bed` AS `bed1`,`e`.`id_sector` AS `id_sector1`,`e`.`sector` AS `sector1`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`a`.`t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t1_date`,date_format(from_unixtime((`a`.`t2` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t2_date`,date_format(from_unixtime((`a`.`t3` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t3_date`,date_format(from_unixtime((`a`.`t4` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t4_date`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y') AS `t0_day`,date_format(from_unixtime((`a`.`t0` / 1000)),'%H:%i:%s') AS `t0_time`,if((date_format(from_unixtime((`a`.`t0` / 1000)),'%H:%i:%s') between '07:00:00' and '18:59:59'),0,1) AS `shift`,`a`.`allocation_time` AS `allocation_time`,`a`.`accept_time` AS `accept_time`,`a`.`response_time` AS `response_time`,`a`.`activity_time` AS `activity_time`,`a`.`total_time` AS `total_time`,concat('',sec_to_time(`a`.`allocation_time`)) AS `allocation`,concat('',sec_to_time(`a`.`accept_time`)) AS `accept`,concat('',sec_to_time(`a`.`response_time`)) AS `response`,concat('',sec_to_time(`a`.`activity_time`)) AS `activity`,concat('',sec_to_time(`a`.`total_time`)) AS `total`,`a`.`handsets` AS `handsets`,`a`.`handset_attendances` AS `handset_attendances`,`a`.`remarks` AS `remarks`,`sg`.`staff_group` AS `staff_group`,`sg`.`id_staff_group` AS `id_staff_group` from ((((((((((`transports` `a` join `transport_types` `b` on((`a`.`id_transport_type` = `b`.`id_transport_type`))) join `transport_reasons` `c` on((`a`.`id_transport_reason` = `c`.`id_transport_reason`))) join `view_beds` `d` on((`a`.`id_bed0` = `d`.`id_bed`))) join `view_beds` `e` on((`a`.`id_bed1` = `e`.`id_bed`))) join `event_sources` `es0` on((`a`.`t0_event_source` = `es0`.`id_event_source`))) left join `staff_groups` `sg` on((`sg`.`id_staff_group` = `a`.`id_staff_group`))) left join `event_sources` `es1` on((`a`.`t1_event_source` = `es1`.`id_event_source`))) left join `event_sources` `es2` on((`a`.`t2_event_source` = `es2`.`id_event_source`))) left join `event_sources` `es3` on((`a`.`t3_event_source` = `es3`.`id_event_source`))) left join `event_sources` `es4` on((`a`.`t4_event_source` = `es4`.`id_event_source`)));
DROP VIEW view_msf_log2;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_msf_log2` AS select `a`.`id_msf_log` AS `id_msf_log`,`a`.`id_transport` AS `id_transport`,`b`.`id_patient` AS `id_patient`,`b`.`patient_name` AS `patient_name`,`b`.`requester_name` AS `requester_name`,`a`.`id_msf` AS `id_msf`,`a`.`id_handset` AS `id_handset`,`a`.`id_msf_state` AS `id_msf_state`,`a`.`reject` AS `reject`,`a`.`timeout` AS `timeout`,`a`.`out_of_range` AS `out_of_range`,`a`.`s0_t0` AS `s0_t0`,`a`.`s0_t1` AS `s0_t1`,`a`.`s1_t0` AS `s1_t0`,`a`.`s1_t1` AS `s1_t1`,`a`.`s2_t0` AS `s2_t0`,`a`.`s2_t1` AS `s2_t1`,((abs((`a`.`s0_t1` - `b`.`t0`)) / 1000) DIV 1) AS `s0_elapsed`,((abs((`a`.`s1_t1` - `a`.`s0_t1`)) / 1000) DIV 1) AS `s1_elapsed`,((abs((`a`.`s2_t1` - `a`.`s1_t1`)) / 1000) DIV 1) AS `s2_elapsed`,sec_to_time(floor((abs((`a`.`s0_t1` - `b`.`t0`)) / 1000))) AS `s0_elapsed_fmt`,sec_to_time(floor((abs((`a`.`s1_t1` - `a`.`s0_t1`)) / 1000))) AS `s1_elapsed_fmt`,sec_to_time(floor((abs((`a`.`s2_t1` - `a`.`s1_t1`)) / 1000))) AS `s2_elapsed_fmt`,date_format(from_unixtime((`a`.`s0_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s0_date`,date_format(from_unixtime((`a`.`s1_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s1_date`,date_format(from_unixtime((`a`.`s2_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s2_date`,`b`.`t0` AS `t0`,date_format(from_unixtime((`b`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`b`.`t0` / 1000)),'%H:%i:%s') AS `t0_time`,if((date_format(from_unixtime((`b`.`t0` / 1000)),'%H:%i:%s') between '07:00:00' and '18:59:59'),0,1) AS `shift`,`b`.`id_transport_type` AS `id_transport_type`,`c`.`transport_type` AS `transport_type`,`b`.`id_transport_reason` AS `id_transport_reason`,`d`.`transport_reason` AS `transport_reason`,`e`.`id_building` AS `id_building0`,`e`.`building` AS `building0`,`e`.`id_wing` AS `id_wing0`,`e`.`wing` AS `wing0`,`e`.`room` AS `room0`,`e`.`bed` AS `bed0`,`e`.`sector` AS `sector0`,`e`.`id_sector` AS `id_sector0`,`f`.`id_building` AS `id_building1`,`f`.`building` AS `building1`,`f`.`id_wing` AS `id_wing1`,`f`.`wing` AS `wing1`,`f`.`room` AS `room1`,`f`.`bed` AS `bed1`,`f`.`sector` AS `sector1`,`f`.`id_sector` AS `id_sector1`,`g`.`msf_state` AS `msf_state`,`h`.`handset` AS `handset`,`h`.`address` AS `address`,concat(`h`.`address`,' (',ifnull(`i`.`staff_member`,`h`.`handset`),')') AS `handset_result`,concat(ifnull(`i`.`staff_member`,`h`.`handset`),' [',`g`.`msf_state`,' ',convert(convert((case when (`a`.`id_msf_state` = 1) then sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) when (`a`.`id_msf_state` = 2) then sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) when (`a`.`id_msf_state` = 3) then sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) else '' end) using latin1) using utf8),']') AS `result`,`i`.`id_staff_member` AS `id_staff_member`,`i`.`registration` AS `registration`,`i`.`staff_member` AS `staff_member`,`sg`.`id_staff_group` AS `id_staff_group`,`sg`.`staff_group` AS `staff_group`,if(((`b`.`t4_event_source` = 7) or ((`b`.`t4_event_source` = 5) and isnull(`b`.`cancel_reason`))),TRUE,FALSE) AS `transport_finished` from (((((((((`msf_log` `a` join `transports` `b` on((`a`.`id_transport` = `b`.`id_transport`))) join `transport_types` `c` on((`b`.`id_transport_type` = `c`.`id_transport_type`))) join `transport_reasons` `d` on((`b`.`id_transport_reason` = `d`.`id_transport_reason`))) join `view_beds` `e` on((`b`.`id_bed0` = `e`.`id_bed`))) join `view_beds` `f` on((`b`.`id_bed1` = `f`.`id_bed`))) join `msf_states` `g` on((`a`.`id_msf_state` = `g`.`id_msf_state`))) join `handsets` `h` on((`a`.`id_handset` = `h`.`id_handset`))) left join `staff_members` `i` on((`a`.`id_staff_member` = `i`.`id_staff_member`))) left join `staff_groups` `sg` on((`b`.`id_staff_group` = `sg`.`id_staff_group`)));

# -- Integração tasy / RDSL / Kafka Confluent
CREATE TABLE `tasy_atendimentos` (
  `id_tasy_atendimento` int(11) NOT NULL AUTO_INCREMENT,
  `nr_atendimento` BIGINT NOT NULL,
  `cd_quarto` int(11) NOT NULL,
  `cd_pessoa_fisica` BIGINT NOT NULL,
  PRIMARY KEY (`id_tasy_atendimento`),
  KEY `IDX_nr_atendimento` (`nr_atendimento`),
  KEY `IDX_cd_quarto` (`cd_quarto`),
  KEY `IDX_cd_pessoa_fisica` (`cd_pessoa_fisica`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_unicode_ci;

CREATE TABLE `tasy_atendimentos_historico` (
  `id_tasy_atendimentos_historico` int(11) NOT NULL AUTO_INCREMENT,
  `id_tasy_atendimento` int(11) NOT NULL,
  `integracao` text COLLATE utf8_unicode_ci NOT NULL,
  PRIMARY KEY (`id_tasy_atendimentos_historico`),
  KEY `fk_tasy_atendimentos_historico_1_idx` (`id_tasy_atendimento`),
  CONSTRAINT `fk_tasy_atendimentos_historico_1` FOREIGN KEY (`id_tasy_atendimento`) REFERENCES `tasy_atendimentos` (`id_tasy_atendimento`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_unicode_ci;

CREATE TABLE `tasy_pessoa_fisica` (
  `id_tasy_pessoa_fisica` int(11) NOT NULL AUTO_INCREMENT,
  `cd_pessoa_fisica` BIGINT NOT NULL,
  `nm_pessoa_fisica` varchar(255) COLLATE utf8_unicode_ci NOT NULL,
  `dt_nascimento` varchar(45) COLLATE utf8_unicode_ci NOT NULL,
  `dt_atualizacao` bigint(20) NOT NULL,
  `integracao` text COLLATE utf8_unicode_ci NOT NULL,
  PRIMARY KEY (`id_tasy_pessoa_fisica`),
  UNIQUE KEY `cd_pessoa_fisica_UNIQUE` (`cd_pessoa_fisica`),
  KEY `IDX_cd_pessoa_fisica` (`nm_pessoa_fisica`),
  KEY `IDX_dt_atualizacao` (`dt_atualizacao`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_unicode_ci;

ALTER TABLE `beds` 
ADD COLUMN `id_tasy_atendimento` INT NULL AFTER `id_surgical_center`,
ADD INDEX `fk_beds_tasy_atendimentos_idx` (`id_tasy_atendimento` ASC);
ALTER TABLE `beds` 
ADD CONSTRAINT `fk_beds_tasy_atendimentos`
  FOREIGN KEY (`id_tasy_atendimento`)
  REFERENCES `tasy_atendimentos` (`id_tasy_atendimento`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;
  
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_beds_tasy` AS select `b`.`id_bed` AS `id_bed`,`a`.`nr_atendimento` AS `id_mv`,`p`.`nm_pessoa_fisica` AS `patient_name`,`p`.`dt_nascimento` AS `birth_date`,`p`.`cd_pessoa_fisica` AS `cd_pessoa_fisica` from ((`beds` `b` join `tasy_atendimentos` `a` on((`b`.`id_tasy_atendimento` = `a`.`id_tasy_atendimento`))) left join `tasy_pessoa_fisica` `p` on((`a`.`cd_pessoa_fisica` = `p`.`cd_pessoa_fisica`)));

INSERT INTO alarm_types (id_alarm_type, alarm_type) VALUES (32, 'Tasy: falha de conectividade');


DELIMITER $$
CREATE DEFINER=`root`@`localhost` PROCEDURE `tasyAtendimento`(nrAtendimento BIGINT, cdQuarto INT, cdPessoaFisica BIGINT, jsonIntegracao TEXT, OUT warn VARCHAR(512), OUT result VARCHAR(512))
BEGIN
	SET @id = NULL;
    SET @quarto = NULL;
    
	SELECT id_tasy_atendimento, cd_quarto INTO @id, @quarto FROM tasy_atendimentos WHERE nr_atendimento=nrAtendimento;
    
    IF @id IS NULL THEN
		INSERT INTO tasy_atendimentos (nr_atendimento, cd_quarto, cd_pessoa_fisica)
        VALUES (nrAtendimento, cdQuarto, cdPessoaFisica);
        SET @id = LAST_INSERT_ID();
        SET @quarto = cdQuarto;
    ELSE
		UPDATE tasy_atendimentos SET cd_quarto=cdQuarto, cd_pessoa_fisica=cdPessoaFisica WHERE id_tasy_atendimento=@id;		
    END IF;
    
    INSERT INTO tasy_atendimentos_historico (id_tasy_atendimento, integracao) VALUES (@id, jsonIntegracao);
    
    SELECT JSON_UNQUOTE(JSON_EXTRACT(jsonIntegracao, '$.ds_tipo_mov')) INTO @tipo;

	SET @prefix = CONCAT('[', @tipo, ':', nrAtendimento, ':O=', @quarto, ':N=', cdQuarto, '] ');
    
    IF @tipo = 'ADMISSION' THEN
		IF cdQuarto <> @quarto THEN
			SET warn = CONCAT(@prefix, 'Affecting 2 different rooms. Only new room will be processed');
        END IF;
		SET @bedId = NULL;
        SELECT id_bed INTO @bedId FROM beds WHERE id_mv_bed=cdQuarto;
        IF @bedId IS NULL THEN
			SET warn = CONCAT(IF(warn IS NULL, @prefix, CONCAT(warn, '. ')), 'No room associated with HIS room ID ', cdQuarto);
		ELSE
			UPDATE beds SET id_tasy_atendimento=@id WHERE id_bed=@bedId;
            SET result = CONCAT(@prefix, 'Bed ID ', @bedId, ' updated with Tasy ID');
		END IF;
    ELSEIF @tipo = 'CANCEL_ADMISSION' THEN
		IF cdQuarto <> @quarto THEN
			SET warn = CONCAT(@prefix, 'Affecting 2 different rooms. Only new room will be processed');
        END IF;
        SET @bedId = NULL;
        SELECT id_bed INTO @bedId FROM beds WHERE id_mv_bed=cdQuarto;
        IF @bedId IS NULL THEN
			SET warn = CONCAT(IF(warn IS NULL, @prefix, CONCAT(warn, '. ')), 'No room associated with HIS room ID ', cdQuarto);
		ELSE
			UPDATE beds SET id_tasy_atendimento=NULL WHERE id_bed=@bedId;
            SET result = CONCAT(@prefix, 'Bed ID ', @bedId, ' cleared from Tasy ID');
		END IF;		
    ELSEIF @tipo = 'TRANSFER' THEN
		IF cdQuarto = @quarto THEN
			SET warn = CONCAT(@prefix, 'Transfering to same room');
            SET @bedId = NULL;
			SELECT id_bed INTO @bedId FROM beds WHERE id_mv_bed=cdQuarto;
			IF @bedId IS NULL THEN
				SET warn = CONCAT(IF(warn IS NULL, @prefix, CONCAT(warn, '. ')), 'No room associated with HIS room ID ', cdQuarto);
			ELSE
				UPDATE beds SET id_tasy_atendimento=@id WHERE id_bed=@bedId;
				SET result = CONCAT(@prefix, 'Bed ID ', @bedId, ' updated with Tasy ID');
			END IF;		
		ELSE
			SET @bedId = NULL;
			SELECT id_bed INTO @bedId FROM beds WHERE id_mv_bed=@quarto;
			IF @bedId IS NULL THEN
				SET warn = CONCAT(@prefix, '(OLD) No room associated with HIS room ID ', @quarto);
			ELSE
				UPDATE beds SET id_tasy_atendimento=NULL WHERE id_bed=@bedId;
				SET result = CONCAT(@prefix, '(OLD) Bed ID ', @bedId, ' cleared from Tasy ID');
			END IF;		
            
            SET @bedId = NULL;
			SELECT id_bed INTO @bedId FROM beds WHERE id_mv_bed=cdQuarto;
			IF @bedId IS NULL THEN
				SET warn = CONCAT(IF(warn IS NULL, @prefix, CONCAT(warn, '. ')), '(NEW) No room associated with HIS room ID ', cdQuarto);
			ELSE
				UPDATE beds SET id_tasy_atendimento=@id WHERE id_bed=@bedId;
				SET result = CONCAT(IF(result IS NULL, @prefix, CONCAT(result, '. ')), '(NEW) Bed ID ', @bedId, ' updated with Tasy ID');
			END IF;		

        END IF;
    ELSEIF @tipo = 'DISCHARGE' THEN
		IF cdQuarto <> @quarto THEN
			SET warn = CONCAT(@prefix, 'Affecting 2 different rooms. Only new room will be processed');
        END IF;
        SET @bedId = NULL;
		SELECT id_bed INTO @bedId FROM beds WHERE id_mv_bed=cdQuarto;
		IF @bedId IS NULL THEN
			SET warn = CONCAT(IF(warn IS NULL, @prefix, CONCAT(warn, '. ')), 'No room associated with HIS room ID ', cdQuarto);
		ELSE        
			UPDATE beds SET id_tasy_atendimento=NULL WHERE id_bed=@bedId;
			SET result = CONCAT(@prefix, 'Bed ID ', @bedId, ' cleared from Tasy ID');
		END IF;
        -- DELETE FROM tasy_pessoa_fisica WHERE cd_pessoa_fisica=cdPessoaFisica;
        -- SET result = CONCAT(IF(result IS NULL, @prefix, CONCAT(result, '. ')), 'Patient ', cdPessoaFisica, ' deleted');        
		UPDATE tasy_pessoa_fisica SET dt_atualizacao = UNIX_TIMESTAMP(NOW()) * 1000 WHERE cd_pessoa_fisica=cdPessoaFisica;
        SET result = CONCAT(IF(result IS NULL, @prefix, CONCAT(result, '. ')), 'Patient ', cdPessoaFisica, ' timestamp updated');        
	ELSEIF @tipo = 'CANCEL_DISCHARGE' THEN
		IF cdQuarto <> @quarto THEN
			SET warn = CONCAT(@prefix, 'Affecting 2 different rooms. Only new room will be processed');
        END IF;
		SET @bedId = NULL;
        SELECT id_bed INTO @bedId FROM beds WHERE id_mv_bed=cdQuarto;
        IF @bedId IS NULL THEN
			SET warn = CONCAT(IF(warn IS NULL, @prefix, CONCAT(warn, '. ')), 'No room associated with HIS room ID ', cdQuarto);
		ELSE			
            UPDATE beds SET id_tasy_atendimento=@id WHERE id_bed=@bedId;
            SET result = CONCAT(@prefix, 'Bed ID ', @bedId, ' updated with Tasy ID');
		END IF;        
    ELSE
		SET @msg = CONCAT(@prefix, 'Unexpected ds_tipo_mov: ', @tipo);
		SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = @msg;
    END IF;
    
END$$
DELIMITER ;

DELIMITER $$
CREATE DEFINER=`root`@`localhost` PROCEDURE `tasyManutencaoPessoaFisica`(hora BIGINT, intervalo BIGINT, OUT excluidas INT)
BEGIN

	DROP TEMPORARY TABLE IF EXISTS tmp_pessoa_fisica;
    CREATE TEMPORARY TABLE tmp_pessoa_fisica (cd_pessoa_fisica INT);
    INSERT INTO tmp_pessoa_fisica
    SELECT p.cd_pessoa_fisica FROM beds b
	INNER JOIN tasy_atendimentos a ON b.id_tasy_atendimento = a.id_tasy_atendimento
	INNER JOIN tasy_pessoa_fisica p ON a.cd_pessoa_fisica = p.cd_pessoa_fisica;
    
    DELETE FROM tasy_pessoa_fisica 
    WHERE hora > dt_atualizacao + intervalo
    AND cd_pessoa_fisica NOT IN (SELECT cd_pessoa_fisica FROM tmp_pessoa_fisica);
    
    SET excluidas = ROW_COUNT();
    
    DROP TEMPORARY TABLE tmp_pessoa_fisica;
    
END$$
DELIMITER ;

DELIMITER $$
CREATE DEFINER=`root`@`localhost` PROCEDURE `tasyPessoaFisica`(cdPessoaFisica BIGINT, nmPessoaFisica VARCHAR(255), dtNascimento VARCHAR(45), dtAtualizacao BIGINT, jsonIntegracao TEXT)
BEGIN
	SET @id = NULL;
    
	SELECT id_tasy_pessoa_fisica INTO @id FROM tasy_pessoa_fisica WHERE cd_pessoa_fisica=cdPessoaFisica;
    if @id IS NULL THEN
		INSERT INTO tasy_pessoa_fisica (cd_pessoa_fisica, nm_pessoa_fisica, dt_nascimento, dt_atualizacao, integracao)
        VALUES (cdPessoaFisica, nmPessoaFisica, dtNascimento, dtAtualizacao, jsonIntegracao);
    ELSE
		UPDATE tasy_pessoa_fisica SET
        cd_pessoa_fisica = cdPessoaFisica,
        nm_pessoa_fisica = nmPessoaFisica,
		dt_nascimento = dtNascimento,
        dt_atualizacao = dtAtualizacao,
        integracao = jsonIntegracao
        WHERE id_tasy_pessoa_fisica = @id;
    END IF;
END$$
DELIMITER ;

# -- HSL / CC
ALTER TABLE `surgeries` 
CHANGE COLUMN `surgery` `surgery` VARCHAR(2048) NULL DEFAULT NULL ;
UPDATE `surgery_notification_types` SET `surgery_notification_type`='Cirurgia alterada' WHERE `id_surgery_notification_type`=9;
INSERT INTO `event_sources` (`id_event_source`, `event_source`) VALUES ('10', 'Centrak');

# -- H9J - Painel acompanhantes
INSERT INTO `user_rights` (`id_user_rights`, `user_rights`) VALUES ('7', 'Painéis cirurgias');

# -- TASY / RDSL: cd_quarto = VARCHAR(64) + dupla alta
ALTER TABLE `tasy_atendimentos` 
CHANGE COLUMN `cd_quarto` `cd_quarto` VARCHAR(64) NOT NULL ;

ALTER TABLE `beds` 
CHANGE COLUMN `id_mv_bed` `id_mv_bed` VARCHAR(64) NULL DEFAULT NULL ;

ALTER TABLE `tasy_atendimentos` 
ADD COLUMN `discharges` INT NOT NULL DEFAULT 0 AFTER `cd_pessoa_fisica`;

DROP PROCEDURE tasyAtendimento;
DELIMITER $$
CREATE DEFINER=`root`@`localhost` PROCEDURE `tasyAtendimento`(nrAtendimento INT, cdQuarto VARCHAR(64), cdPessoaFisica INT, jsonIntegracao TEXT, OUT warn VARCHAR(512), OUT result VARCHAR(512))
BEGIN
	SET @id = NULL;
    SET @quarto = NULL;
    SET @discharges = NULL;
    
	SELECT id_tasy_atendimento, cd_quarto, discharges INTO @id, @quarto, @discharges FROM tasy_atendimentos WHERE nr_atendimento=nrAtendimento;
    
    IF @id IS NULL THEN
		INSERT INTO tasy_atendimentos (nr_atendimento, cd_quarto, cd_pessoa_fisica)
        VALUES (nrAtendimento, cdQuarto, cdPessoaFisica);
        SET @id = LAST_INSERT_ID();
        SET @quarto = cdQuarto;
    ELSE
		UPDATE tasy_atendimentos SET cd_quarto=cdQuarto, cd_pessoa_fisica=cdPessoaFisica WHERE id_tasy_atendimento=@id;		
    END IF;
    
    INSERT INTO tasy_atendimentos_historico (id_tasy_atendimento, integracao) VALUES (@id, jsonIntegracao);
    
    SELECT JSON_UNQUOTE(JSON_EXTRACT(jsonIntegracao, '$.ds_tipo_mov')) INTO @tipo;

	SET @prefix = CONCAT('[', @tipo, ':', nrAtendimento, ':O=', @quarto, ':N=', cdQuarto, '] ');
    
    IF @tipo = 'ADMISSION' THEN
		IF cdQuarto <> @quarto THEN
			SET warn = CONCAT(@prefix, 'Affecting 2 different rooms. Only new room will be processed');
        END IF;
		SET @bedId = NULL;
        SELECT id_bed INTO @bedId FROM beds WHERE id_mv_bed=cdQuarto;
        IF @bedId IS NULL THEN
			SET warn = CONCAT(IF(warn IS NULL, @prefix, CONCAT(warn, '. ')), 'No room associated with HIS room ID ', cdQuarto);
		ELSE
			UPDATE beds SET id_tasy_atendimento=@id WHERE id_bed=@bedId;
            SET result = CONCAT(@prefix, 'Bed ID ', @bedId, ' updated with Tasy ID');
		END IF;
    ELSEIF @tipo = 'CANCEL_ADMISSION' THEN
		IF cdQuarto <> @quarto THEN
			SET warn = CONCAT(@prefix, 'Affecting 2 different rooms. Only new room will be processed');
        END IF;
        SET @bedId = NULL;
        SELECT id_bed INTO @bedId FROM beds WHERE id_mv_bed=cdQuarto;
        IF @bedId IS NULL THEN
			SET warn = CONCAT(IF(warn IS NULL, @prefix, CONCAT(warn, '. ')), 'No room associated with HIS room ID ', cdQuarto);
		ELSE
			UPDATE beds SET id_tasy_atendimento=NULL WHERE id_bed=@bedId;
            SET result = CONCAT(@prefix, 'Bed ID ', @bedId, ' cleared from Tasy ID');
		END IF;		
    ELSEIF @tipo = 'TRANSFER' THEN
		IF cdQuarto = @quarto THEN
			SET warn = CONCAT(@prefix, 'Transfering to same room');
            SET @bedId = NULL;
			SELECT id_bed INTO @bedId FROM beds WHERE id_mv_bed=cdQuarto;
			IF @bedId IS NULL THEN
				SET warn = CONCAT(IF(warn IS NULL, @prefix, CONCAT(warn, '. ')), 'No room associated with HIS room ID ', cdQuarto);
			ELSE
				UPDATE beds SET id_tasy_atendimento=@id WHERE id_bed=@bedId;
				SET result = CONCAT(@prefix, 'Bed ID ', @bedId, ' updated with Tasy ID');
			END IF;		
		ELSE
			SET @bedId = NULL;
			SELECT id_bed INTO @bedId FROM beds WHERE id_mv_bed=@quarto;
			IF @bedId IS NULL THEN
				SET warn = CONCAT(@prefix, '(OLD) No room associated with HIS room ID ', @quarto);
			ELSE
				UPDATE beds SET id_tasy_atendimento=NULL WHERE id_bed=@bedId;
				SET result = CONCAT(@prefix, '(OLD) Bed ID ', @bedId, ' cleared from Tasy ID');
			END IF;		
            
            SET @bedId = NULL;
			SELECT id_bed INTO @bedId FROM beds WHERE id_mv_bed=cdQuarto;
			IF @bedId IS NULL THEN
				SET warn = CONCAT(IF(warn IS NULL, @prefix, CONCAT(warn, '. ')), '(NEW) No room associated with HIS room ID ', cdQuarto);
			ELSE
				UPDATE beds SET id_tasy_atendimento=@id WHERE id_bed=@bedId;
				SET result = CONCAT(IF(result IS NULL, @prefix, CONCAT(result, '. ')), '(NEW) Bed ID ', @bedId, ' updated with Tasy ID');
			END IF;		

        END IF;
    ELSEIF @tipo = 'DISCHARGE' THEN
		IF cdQuarto <> @quarto THEN
			SET warn = CONCAT(@prefix, 'Affecting 2 different rooms. Only new room will be processed');
        END IF;
        SET @discharges = @discharges + 1;
        UPDATE tasy_atendimentos SET discharges = @discharges WHERE id_tasy_atendimento=@id;
        
        SET @bedId = NULL;
		SELECT id_bed INTO @bedId FROM beds WHERE id_mv_bed=cdQuarto;
		IF @bedId IS NULL THEN
			SET warn = CONCAT(IF(warn IS NULL, @prefix, CONCAT(warn, '. ')), 'No room associated with HIS room ID ', cdQuarto);
		ELSEIF @discharges <> 2 THEN
		 	SET warn = CONCAT(IF(warn IS NULL, @prefix, CONCAT(warn, '. ')), 'Waiting for the final discharge (discharges=', @discharges, ')', cdQuarto);
		ELSE
			UPDATE beds SET id_tasy_atendimento=NULL WHERE id_bed=@bedId;
			SET result = CONCAT(@prefix, 'Bed ID ', @bedId, ' cleared from Tasy ID');
		END IF;
        -- DELETE FROM tasy_pessoa_fisica WHERE cd_pessoa_fisica=cdPessoaFisica;
        -- SET result = CONCAT(IF(result IS NULL, @prefix, CONCAT(result, '. ')), 'Patient ', cdPessoaFisica, ' deleted');        
		UPDATE tasy_pessoa_fisica SET dt_atualizacao = UNIX_TIMESTAMP(NOW()) * 1000 WHERE cd_pessoa_fisica=cdPessoaFisica;
        SET result = CONCAT(IF(result IS NULL, @prefix, CONCAT(result, '. ')), 'Patient ', cdPessoaFisica, ' timestamp updated');        
	ELSEIF @tipo = 'CANCEL_DISCHARGE' THEN
		IF cdQuarto <> @quarto THEN
			SET warn = CONCAT(@prefix, 'Affecting 2 different rooms. Only new room will be processed');
        END IF;
        -- SET @discharges = @discharges - 1;
        SET @discharges = 0;
        UPDATE tasy_atendimentos SET discharges = @discharges WHERE id_tasy_atendimento=@id;        
		SET @bedId = NULL;
        SELECT id_bed INTO @bedId FROM beds WHERE id_mv_bed=cdQuarto;
        IF @bedId IS NULL THEN
			SET warn = CONCAT(IF(warn IS NULL, @prefix, CONCAT(warn, '. ')), 'No room associated with HIS room ID ', cdQuarto);
		ELSE			
            UPDATE beds SET id_tasy_atendimento=@id WHERE id_bed=@bedId;
            SET result = CONCAT(@prefix, 'Bed ID ', @bedId, ' updated with Tasy ID');
		END IF;        
    ELSE
		SET @msg = CONCAT(@prefix, 'Unexpected ds_tipo_mov: ', @tipo);
		SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = @msg;
    END IF;
    
END$$
DELIMITER ;

# -- Correções nas exportações (SEC_TO_TIME como VARCHAR):
DROP VIEW IF EXISTS view_msf_log;
DROP VIEW IF EXISTS view_msf_log2;
DROP VIEW IF EXISTS view_msf_log3;
DROP VIEW IF EXISTS view_tap_log;
DROP VIEW IF EXISTS view_attendances;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_msf_log` AS select `a`.`id_msf_log` AS `id_msf_log`,`a`.`id_event` AS `id_event`,`a`.`id_msf` AS `id_msf`,`a`.`id_handset` AS `id_handset`,`a`.`id_msf_state` AS `id_msf_state`,`a`.`task` AS `task`,`a`.`s0_t0` AS `s0_t0`,`a`.`s0_t1` AS `s0_t1`,`a`.`s1_t0` AS `s1_t0`,`a`.`s1_t1` AS `s1_t1`,`a`.`s2_t0` AS `s2_t0`,`a`.`s2_t1` AS `s2_t1`,(((`a`.`s0_t1` - `b`.`t0`) / 1000) DIV 1) AS `s0_elapsed`,(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000) DIV 1) AS `s1_elapsed`,(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000) DIV 1) AS `s2_elapsed`,concat('',sec_to_time(floor((abs((`a`.`s0_t1` - `b`.`t0`)) / 1000)))) AS `s0_elapsed_fmt`,concat('',sec_to_time(floor((abs((`a`.`s1_t1` - `a`.`s0_t1`)) / 1000)))) AS `s1_elapsed_fmt`,concat('',sec_to_time(floor((abs((`a`.`s2_t1` - `a`.`s1_t1`)) / 1000)))) AS `s2_elapsed_fmt`,date_format(from_unixtime((`a`.`s0_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s0_date`,date_format(from_unixtime((`a`.`s1_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s1_date`,date_format(from_unixtime((`a`.`s2_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s2_date`,`b`.`t0` AS `t0`,date_format(from_unixtime((`b`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,`g`.`id_event_category` AS `id_event_category`,`g`.`event_category` AS `event_category`,`c`.`id_event_type` AS `id_event_type`,`c`.`event_type` AS `event_type`,`d`.`id_building` AS `id_building`,`d`.`building` AS `building`,`d`.`id_wing` AS `id_wing`,`d`.`wing` AS `wing`,`d`.`room` AS `room`,`d`.`bed` AS `bed`,`e`.`msf_state` AS `msf_state`,`f`.`handset` AS `handset`,`f`.`address` AS `address`,concat(ifnull(`h`.`staff_member`,`f`.`handset`),' [',`e`.`msf_state`,' ',convert(convert((case when (`a`.`id_msf_state` = 1) then sec_to_time(floor((abs((`a`.`s0_t1` - `b`.`t0`)) / 1000))) when (`a`.`id_msf_state` = 2) then sec_to_time(floor((abs((`a`.`s1_t1` - `a`.`s0_t1`)) / 1000))) when (`a`.`id_msf_state` = 3) then sec_to_time(floor((abs((`a`.`s2_t1` - `a`.`s1_t1`)) / 1000))) else '' end) using latin1) using utf8),']') AS `result`,`h`.`id_staff_member` AS `id_staff_member`,`h`.`registration` AS `registration`,`h`.`staff_member` AS `staff_member` from (((((((`msf_log` `a` join `events` `b` on((`a`.`id_event` = `b`.`id_event`))) join `event_types` `c` on((`b`.`id_event_type` = `c`.`id_event_type`))) join `view_beds` `d` on((`b`.`id_bed` = `d`.`id_bed`))) join `msf_states` `e` on((`a`.`id_msf_state` = `e`.`id_msf_state`))) join `handsets` `f` on((`a`.`id_handset` = `f`.`id_handset`))) join `event_categories` `g` on((`c`.`id_event_category` = `g`.`id_event_category`))) left join `staff_members` `h` on((`a`.`id_staff_member` = `h`.`id_staff_member`)));
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_msf_log2` AS select `a`.`id_msf_log` AS `id_msf_log`,`a`.`id_transport` AS `id_transport`,`b`.`id_patient` AS `id_patient`,`b`.`patient_name` AS `patient_name`,`b`.`requester_name` AS `requester_name`,`a`.`id_msf` AS `id_msf`,`a`.`id_handset` AS `id_handset`,`a`.`id_msf_state` AS `id_msf_state`,`a`.`reject` AS `reject`,`a`.`timeout` AS `timeout`,`a`.`out_of_range` AS `out_of_range`,`a`.`s0_t0` AS `s0_t0`,`a`.`s0_t1` AS `s0_t1`,`a`.`s1_t0` AS `s1_t0`,`a`.`s1_t1` AS `s1_t1`,`a`.`s2_t0` AS `s2_t0`,`a`.`s2_t1` AS `s2_t1`,((abs((`a`.`s0_t1` - `b`.`t0`)) / 1000) DIV 1) AS `s0_elapsed`,((abs((`a`.`s1_t1` - `a`.`s0_t1`)) / 1000) DIV 1) AS `s1_elapsed`,((abs((`a`.`s2_t1` - `a`.`s1_t1`)) / 1000) DIV 1) AS `s2_elapsed`,concat('',sec_to_time(floor((abs((`a`.`s0_t1` - `b`.`t0`)) / 1000)))) AS `s0_elapsed_fmt`,concat('',sec_to_time(floor((abs((`a`.`s1_t1` - `a`.`s0_t1`)) / 1000)))) AS `s1_elapsed_fmt`,concat('',sec_to_time(floor((abs((`a`.`s2_t1` - `a`.`s1_t1`)) / 1000)))) AS `s2_elapsed_fmt`,date_format(from_unixtime((`a`.`s0_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s0_date`,date_format(from_unixtime((`a`.`s1_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s1_date`,date_format(from_unixtime((`a`.`s2_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s2_date`,`b`.`t0` AS `t0`,date_format(from_unixtime((`b`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`b`.`t0` / 1000)),'%H:%i:%s') AS `t0_time`,if((date_format(from_unixtime((`b`.`t0` / 1000)),'%H:%i:%s') between '07:00:00' and '18:59:59'),0,1) AS `shift`,`b`.`id_transport_type` AS `id_transport_type`,`c`.`transport_type` AS `transport_type`,`b`.`id_transport_reason` AS `id_transport_reason`,`d`.`transport_reason` AS `transport_reason`,`e`.`id_building` AS `id_building0`,`e`.`building` AS `building0`,`e`.`id_wing` AS `id_wing0`,`e`.`wing` AS `wing0`,`e`.`room` AS `room0`,`e`.`bed` AS `bed0`,`e`.`sector` AS `sector0`,`e`.`id_sector` AS `id_sector0`,`f`.`id_building` AS `id_building1`,`f`.`building` AS `building1`,`f`.`id_wing` AS `id_wing1`,`f`.`wing` AS `wing1`,`f`.`room` AS `room1`,`f`.`bed` AS `bed1`,`f`.`sector` AS `sector1`,`f`.`id_sector` AS `id_sector1`,`g`.`msf_state` AS `msf_state`,`h`.`handset` AS `handset`,`h`.`address` AS `address`,concat(`h`.`address`,' (',ifnull(`i`.`staff_member`,`h`.`handset`),')') AS `handset_result`,concat(ifnull(`i`.`staff_member`,`h`.`handset`),' [',`g`.`msf_state`,' ',convert(convert((case when (`a`.`id_msf_state` = 1) then sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) when (`a`.`id_msf_state` = 2) then sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) when (`a`.`id_msf_state` = 3) then sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) else '' end) using latin1) using utf8),']') AS `result`,`i`.`id_staff_member` AS `id_staff_member`,`i`.`registration` AS `registration`,`i`.`staff_member` AS `staff_member`,`sg`.`id_staff_group` AS `id_staff_group`,`sg`.`staff_group` AS `staff_group`,if(((`b`.`t4_event_source` = 7) or ((`b`.`t4_event_source` = 5) and isnull(`b`.`cancel_reason`))),TRUE,FALSE) AS `transport_finished` from (((((((((`msf_log` `a` join `transports` `b` on((`a`.`id_transport` = `b`.`id_transport`))) join `transport_types` `c` on((`b`.`id_transport_type` = `c`.`id_transport_type`))) join `transport_reasons` `d` on((`b`.`id_transport_reason` = `d`.`id_transport_reason`))) join `view_beds` `e` on((`b`.`id_bed0` = `e`.`id_bed`))) join `view_beds` `f` on((`b`.`id_bed1` = `f`.`id_bed`))) join `msf_states` `g` on((`a`.`id_msf_state` = `g`.`id_msf_state`))) join `handsets` `h` on((`a`.`id_handset` = `h`.`id_handset`))) left join `staff_members` `i` on((`a`.`id_staff_member` = `i`.`id_staff_member`))) left join `staff_groups` `sg` on((`b`.`id_staff_group` = `sg`.`id_staff_group`)));
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_msf_log3` AS select `a`.`id_msf_log` AS `id_msf_log`,`a`.`id_handset_event` AS `id_handset_event`,`b`.`address` AS `alarm_address`,`b`.`handset` AS `alarm_handset`,`b`.`staff_member` AS `alarm_staff_member`,`a`.`id_msf` AS `id_msf`,`a`.`id_handset` AS `id_handset`,`a`.`id_msf_state` AS `id_msf_state`,`a`.`reject` AS `reject`,`a`.`timeout` AS `timeout`,`a`.`out_of_range` AS `out_of_range`,`a`.`s0_t0` AS `s0_t0`,`a`.`s0_t1` AS `s0_t1`,`a`.`s1_t0` AS `s1_t0`,`a`.`s1_t1` AS `s1_t1`,`a`.`s2_t0` AS `s2_t0`,`a`.`s2_t1` AS `s2_t1`,((abs((`a`.`s0_t1` - `b`.`t0`)) / 1000) DIV 1) AS `s0_elapsed`,((abs((`a`.`s1_t1` - `a`.`s0_t1`)) / 1000) DIV 1) AS `s1_elapsed`,((abs((`a`.`s2_t1` - `a`.`s1_t1`)) / 1000) DIV 1) AS `s2_elapsed`,concat('',sec_to_time(floor((abs((`a`.`s0_t1` - `b`.`t0`)) / 1000)))) AS `s0_elapsed_fmt`,concat('',sec_to_time(floor((abs((`a`.`s1_t1` - `a`.`s0_t1`)) / 1000)))) AS `s1_elapsed_fmt`,concat('',sec_to_time(floor((abs((`a`.`s2_t1` - `a`.`s1_t1`)) / 1000)))) AS `s2_elapsed_fmt`,date_format(from_unixtime((`a`.`s0_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s0_date`,date_format(from_unixtime((`a`.`s1_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s1_date`,date_format(from_unixtime((`a`.`s2_t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `s2_date`,`b`.`t0` AS `t0`,date_format(from_unixtime((`b`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`b`.`t0` / 1000)),'%H:%i:%s') AS `t0_time`,`g`.`msf_state` AS `msf_state`,`h`.`handset` AS `handset`,`h`.`address` AS `address`,concat(`h`.`address`,' (',ifnull(`i`.`staff_member`,`h`.`handset`),')') AS `handset_result`,concat(ifnull(`i`.`staff_member`,`h`.`handset`),' [',`g`.`msf_state`,' ',convert(convert((case when (`a`.`id_msf_state` = 1) then sec_to_time(floor(((`a`.`s0_t1` - `b`.`t0`) / 1000))) when (`a`.`id_msf_state` = 2) then sec_to_time(floor(((`a`.`s1_t1` - `a`.`s0_t1`) / 1000))) when (`a`.`id_msf_state` = 3) then sec_to_time(floor(((`a`.`s2_t1` - `a`.`s1_t1`) / 1000))) else '' end) using latin1) using utf8),']') AS `result`,`i`.`id_staff_member` AS `id_staff_member`,`i`.`registration` AS `registration`,`i`.`staff_member` AS `staff_member` from ((((`msf_log` `a` join `view_handset_events` `b` on((`a`.`id_handset_event` = `b`.`id_handset_event`))) join `msf_states` `g` on((`a`.`id_msf_state` = `g`.`id_msf_state`))) join `handsets` `h` on((`a`.`id_handset` = `h`.`id_handset`))) left join `staff_members` `i` on((`a`.`id_staff_member` = `i`.`id_staff_member`)));
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_tap_log` AS select `a`.`id_tap_log` AS `id_tap_log`,`a`.`id_event` AS `id_event`,`a`.`message` AS `message`,`a`.`address` AS `address`,`a`.`start_time` AS `start_time`,`a`.`end_time` AS `end_time`,`a`.`response` AS `response`,`a`.`ttl` AS `ttl`,`a`.`id_task` AS `id_task`,`a`.`pager_task` AS `pager_task`,`a`.`step` AS `step`,date_format(from_unixtime((`a`.`start_time` / 1000)),'%d/%m/%Y %H:%i:%s') AS `start_date`,date_format(from_unixtime((`a`.`end_time` / 1000)),'%d/%m/%Y %H:%i:%s') AS `end_date`,(((`a`.`end_time` - `a`.`start_time`) / 1000) DIV 1) AS `total_time`,concat('',sec_to_time(floor(((`a`.`end_time` - `a`.`start_time`) / 1000)))) AS `total`,`e`.`id_event_category` AS `id_event_category`,`e`.`event_category` AS `event_category`,`c`.`id_event_type` AS `id_event_type`,`c`.`event_type` AS `event_type`,`d`.`id_building` AS `id_building`,`d`.`building` AS `building`,`d`.`id_wing` AS `id_wing`,`d`.`wing` AS `wing`,`d`.`room` AS `room`,`d`.`bed` AS `bed` from ((((`tap_log` `a` join `events` `b` on((`a`.`id_event` = `b`.`id_event`))) join `event_types` `c` on((`b`.`id_event_type` = `c`.`id_event_type`))) join `view_beds` `d` on((`b`.`id_bed` = `d`.`id_bed`))) join `event_categories` `e` on((`c`.`id_event_category` = `e`.`id_event_category`)));
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_attendances` AS select `a`.`id_attendance` AS `id_attendance`,`a`.`id_event` AS `id_event`,`a`.`id_exit_reason` AS `id_exit_reason`,`a`.`id_staff_member` AS `id_staff_member`,`a`.`card` AS `card`,`a`.`staff_member` AS `staff_member`,`a`.`enter_epoch` AS `enter_epoch`,`a`.`exit_epoch` AS `exit_epoch`,(((`a`.`exit_epoch` - `a`.`enter_epoch`) / 1000) DIV 1) AS `elapsed`,concat('',sec_to_time(floor(((`a`.`exit_epoch` - `a`.`enter_epoch`) / 1000)))) AS `elapsed_fmt`,date_format(from_unixtime((`a`.`exit_epoch` / 1000)),'%d/%m/%Y %H:%i:%s') AS `exit_date`,date_format(from_unixtime((`a`.`enter_epoch` / 1000)),'%d/%m/%Y %H:%i:%s') AS `enter_date`,`c`.`id_event_type` AS `id_event_type`,`c`.`event_type` AS `event_type`,`d`.`id_wing` AS `id_wing`,`d`.`id_building` AS `id_building`,`d`.`building` AS `building`,`d`.`wing` AS `wing`,`d`.`room` AS `room`,`d`.`bed` AS `bed`,`e`.`exit_reason` AS `exit_reason`,`f`.`id_event_category` AS `id_event_category`,`f`.`event_category` AS `event_category`,`a`.`id_badge` AS `id_badge`,`g`.`badge` AS `badge`,`g`.`badge_name` AS `badge_name`,`vsg`.`id_groups` AS `id_groups`,`vsg`.`groups` AS `groups` from (((((((`attendances` `a` join `events` `b` on((`a`.`id_event` = `b`.`id_event`))) join `event_types` `c` on((`b`.`id_event_type` = `c`.`id_event_type`))) join `view_beds` `d` on((`b`.`id_bed` = `d`.`id_bed`))) join `exit_reasons` `e` on((`a`.`id_exit_reason` = `e`.`id_exit_reason`))) join `event_categories` `f` on((`c`.`id_event_category` = `f`.`id_event_category`))) left join `badges` `g` on((`a`.`id_badge` = `g`.`id_badge`))) left join `view_staff_members` `vsg` on((`a`.`id_staff_member` = `vsg`.`id_staff_member`)));

# -- Correção na migração de cirurgia
DROP PROCEDURE IF EXISTS updateSurgeryOnMapOrg;
DELIMITER $$
CREATE DEFINER=`root`@`localhost` PROCEDURE `updateSurgeryOnMapOrg`(surgeryId int)
me:BEGIN
	SELECT id_original_surgery_map, id_mv into @orgMapId, @aviso FROM surgeries WHERE id_surgery=surgeryId;
    IF @orgMapId IS NULL THEN
		LEAVE me;
	END IF;
    SELECT id_surgery INTO @surgery FROM surgeries WHERE id_surgery_map=@orgMapId AND id_mv=@aviso;
    IF @surgery IS NULL THEN
		LEAVE me;
	END IF;
    
    UPDATE surgeries old, 
    (SELECT * FROM surgeries WHERE id_surgery=surgeryId) cur
    SET 
    old.schedule_start=cur.schedule_start,
    old.schedule_end=cur.schedule_end,
    old.setup_start=cur.setup_start,
    old.setup_end=cur.setup_end,
    old.current_start=cur.current_start,
    old.current_end=cur.current_end,
    old.patient=cur.patient,
    old.id_mv_surgeon=cur.id_mv_surgeon,
    old.surgeon=cur.surgeon,
    old.id_mv_surgery=cur.id_mv_surgery,
    old.surgery=cur.surgery,
    old.remarks=cur.remarks,
    old.report=cur.report,
    old.id_transport=cur.id_transport,
    old.id_patient_delay=cur.id_patient_delay,
    old.id_centrak_tag=cur.id_centrak_tag,
    old.surgeon_panel_ready=cur.surgeon_panel_ready,
    old.tag_checkin_date=cur.tag_checkin_date,
    old.tag_room_date=cur.tag_room_date,
    old.tag_ar_date=cur.tag_ar_date,
    old.tag_checkout_date=cur.tag_checkout_date,
    old.priority_cleaning=cur.priority_cleaning
    WHERE old.id_surgery=@surgery;
    
    UPDATE surgery_surgery_steps old
    INNER JOIN (SELECT * FROM surgery_surgery_steps WHERE id_surgery=surgeryId) cur
    ON old.id_surgery_step=cur.id_surgery_step
    SET 
    old.date_executed=cur.date_executed,
    old.id_event_source=cur.id_event_source,
    old.event_data=cur.event_data
    WHERE old.id_surgery=@surgery;
    
END$$
DELIMITER ;

# -- add enabled field to transport_types / transport_reasons
ALTER TABLE `transport_reasons` 
ADD COLUMN `enabled` BIT(1) NOT NULL DEFAULT 1 AFTER `id_transport_reason`;

ALTER TABLE `transport_types` 
ADD COLUMN `enabled` BIT(1) NOT NULL DEFAULT 1 AFTER `id_transport_type`;

# -- add mv ID to tag tracking
DROP VIEW view_bed_centrak_monitors;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_bed_centrak_monitors` AS select `a`.`id_bed_centrak_monitor` AS `id_bed_centrak_monitor`,`a`.`id_bed` AS `id_bed`,`a`.`id_centrak_monitor` AS `id_centrak_monitor`,`b`.`id_centrak_monitor_type` AS `id_centrak_monitor_type`,`b`.`centrak_monitor` AS `centrak_monitor`,`b`.`monitor` AS `monitor`,`b`.`out_of_range` AS `out_of_range`,`b`.`lbi` AS `lbi`,`b`.`last_read` AS `last_read`,`c`.`building` AS `building`,`c`.`wing` AS `wing`,`c`.`room` AS `room`,`c`.`bed` AS `bed`,`c`.`beds` AS `beds`,`c`.`id_mv_bed` AS `id_mv_bed` from ((`bed_centrak_monitors` `a` join `centrak_monitors` `b` on((`a`.`id_centrak_monitor` = `b`.`id_centrak_monitor`))) join `view_beds` `c` on((`a`.`id_bed` = `c`.`id_bed`)));

# -- hl7 adt
CREATE TABLE `hl7_patients` (
  `id_hl7_patient` int(11) NOT NULL AUTO_INCREMENT,
  `his_id` bigint(20) NOT NULL,
  `patient_name` varchar(255) COLLATE utf8_unicode_ci NOT NULL,
  `birth_date` varchar(45) COLLATE utf8_unicode_ci NOT NULL,
  `date_updated` bigint(20) NOT NULL,
  `room_id` varchar(45) COLLATE utf8_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id_hl7_patient`),
  UNIQUE KEY `his_id_UNIQUE` (`his_id`),
  KEY `IDX_patient_name` (`patient_name`),
  KEY `IDX_date_updated` (`date_updated`),
  KEY `IDX_room_id` (`room_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_unicode_ci;

CREATE TABLE `hl7_patient_history` (
  `id_hl7_patient_history` int(11) NOT NULL AUTO_INCREMENT,
  `id_hl7_patient` int(11) NOT NULL,
  `date_updated` bigint(20) NOT NULL,
  `hl7_message` text COLLATE utf8_unicode_ci NOT NULL,
  PRIMARY KEY (`id_hl7_patient_history`),
  KEY `IDX_date_updated` (`date_updated`),
  KEY `fk_id_hl7_patient_history_1_idx` (`id_hl7_patient`),
  CONSTRAINT `fk_id_hl7_patient_history_1` FOREIGN KEY (`id_hl7_patient`) REFERENCES `hl7_patients` (`id_hl7_patient`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_unicode_ci;

ALTER TABLE `beds` 
ADD COLUMN `id_hl7_patient` INT NULL AFTER `id_tasy_atendimento`,
ADD INDEX `fk_beds_3_idx` (`id_hl7_patient` ASC);
ALTER TABLE `beds` 
ADD CONSTRAINT `fk_beds_hl7_patients`
  FOREIGN KEY (`id_hl7_patient`)
  REFERENCES `hl7_patients` (`id_hl7_patient`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;

CREATE VIEW `view_beds_hl7` AS select `b`.`id_bed` AS `id_bed`,`a`.`his_id` AS `id_mv`,`a`.`patient_name` AS `patient_name`,concat(substr(`a`.`birth_date`,7,2),'/',substr(`a`.`birth_date`,5,2),'/',substr(`a`.`birth_date`,1,4)) AS `birth_date` from (`beds` `b` join `hl7_patients` `a` on((`b`.`id_hl7_patient` = `a`.`id_hl7_patient`)));

DROP PROCEDURE IF EXISTS `hl7AdtUpdate`;
DELIMITER $$
CREATE DEFINER=`root`@`localhost` PROCEDURE `hl7AdtUpdate`(hisId INT, patientName VARCHAR(64), birthDate VARCHAR(32), roomId VARCHAR(64), hisId2 INT, patientName2 VARCHAR(64), birthDate2 VARCHAR(32), roomId2 VARCHAR(64), oper VARCHAR(32),  hl7Message TEXT, dateUpdated BIGINT, OUT warn VARCHAR(512), OUT result VARCHAR(512))
BEGIN
	SET @id = NULL;
    SET @room = NULL;
    
	SELECT id_hl7_patient, room_id INTO @id, @room FROM hl7_patients WHERE his_id=hisId;
    
	SET @prefix = CONCAT('[', oper, ':', IFNULL(hisId,'NULL'), ':O=', IFNULL(@room, 'NULL'), ':N=', IFNULL(roomId, 'NULL'), '] ');
    
    IF oper = 'REGISTRATION' THEN
		IF NOT ISNULL(@id ) THEN
			SET @msg = CONCAT(@prefix, 'PATIENT ALREADY REGISTERED');
			SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = @msg;
		ELSE
			INSERT INTO hl7_patients (his_id, patient_name, birth_date, date_updated)
			VALUES (hisId, patientName, birthDate, dateUpdated);
			SET result = CONCAT(@prefix, 'Patient registered');
			SET @id = LAST_INSERT_ID();
		END IF;
	ELSEIF oper = 'ADMISSION' THEN
		IF ISNULL(@id) THEN
			SET warn = CONCAT(@prefix, 'Forcing patient registration');
			INSERT INTO hl7_patients (his_id, patient_name, birth_date, date_updated)
			VALUES (hisId, patientName, birthDate, dateUpdated);
			SET @id = LAST_INSERT_ID();	
		ELSEIF NOT ISNULL(@room) THEN
			SET warn = CONCAT(@prefix, 'Existing room should be null');
        END IF;	
		SET @bedId = NULL;
        SELECT id_bed INTO @bedId FROM beds WHERE hl7=roomId;
        IF @bedId IS NULL THEN
			SET warn = CONCAT(IF(warn IS NULL, @prefix, CONCAT(warn, '. ')), 'No room associated with HIS room ID ', roomId);
		ELSE
			UPDATE beds SET id_hl7_patient=@id WHERE id_bed=@bedId;
            SET result = CONCAT(@prefix, 'Bed ID ', @bedId, ' updated with HL7 ID');
		END IF;
		UPDATE hl7_patients SET date_updated=dateUpdated, room_id=roomId WHERE id_hl7_patient=@id;
    ELSEIF oper = 'CANCEL_ADMISSION' THEN
		IF ISNULL(@id) THEN
			SET warn = CONCAT(@prefix, 'Forcing patient registration');
			INSERT INTO hl7_patients (his_id, patient_name, birth_date, date_updated)
			VALUES (hisId, patientName, birthDate, dateUpdated);
			SET @id = LAST_INSERT_ID();	
		ELSEIF ISNULL(@room) THEN
			SET warn = CONCAT(@prefix, 'Existing room is null');
        ELSE
			SET @bedId = NULL;
			SELECT id_bed INTO @bedId FROM beds WHERE hl7=@room;
			IF @bedId IS NULL THEN
				SET warn = CONCAT(IF(warn IS NULL, @prefix, CONCAT(warn, '. ')), 'No room associated with HIS room ID ', @room);
			ELSE
				UPDATE beds SET id_hl7_patient=NULL WHERE id_bed=@bedId;
				SET result = CONCAT(@prefix, 'Bed ID ', @bedId, ' cleared from HL7 ID');
			END IF;
		END IF;
		UPDATE hl7_patients SET date_updated=dateUpdated, room_id=NULL WHERE id_hl7_patient=@id;
    ELSEIF oper = 'TRANSFER' OR oper = "CANCEL_TRANSFER" THEN
		IF ISNULL(@id) THEN
			SET warn = CONCAT(@prefix, 'Forcing patient registration');
			INSERT INTO hl7_patients (his_id, patient_name, birth_date, date_updated)
			VALUES (hisId, patientName, birthDate, dateUpdated);
			SET @id = LAST_INSERT_ID();	
		ELSEIF ISNULL(@room) THEN
			SET warn = CONCAT(@prefix, 'Existing room is null');
        END IF;
		IF NOT ISNULL(@room) AND roomId = @room THEN
			SET warn = CONCAT(IF(warn IS NULL, @prefix, CONCAT(warn, '. ')), 'Transfering to same room');
            SET @bedId = NULL;
			SELECT id_bed INTO @bedId FROM beds WHERE hl7=roomId;
			IF @bedId IS NULL THEN
				SET warn = CONCAT(IF(warn IS NULL, @prefix, CONCAT(warn, '. ')), 'No room associated with HIS room ID ', roomId);
			ELSE
				UPDATE beds SET id_hl7_patient=@id WHERE id_bed=@bedId;
				SET result = CONCAT(@prefix, 'Bed ID ', @bedId, ' updated with HL7 ID');
			END IF;		
		ELSE
			SET @bedId = NULL;
			SELECT id_bed INTO @bedId FROM beds WHERE hl7=@room;
			IF @bedId IS NULL THEN
				SET warn = CONCAT(@prefix, '(OLD) No room associated with HIS room ID ', @room);
			ELSE
				UPDATE beds SET id_hl7_patient=NULL WHERE id_bed=@bedId;
				SET result = CONCAT(@prefix, '(OLD) Bed ID ', @bedId, ' cleared from HL7 ID');
			END IF;		
            
            SET @bedId = NULL;
			SELECT id_bed INTO @bedId FROM beds WHERE hl7=roomId;
			IF @bedId IS NULL THEN
				SET warn = CONCAT(IF(warn IS NULL, @prefix, CONCAT(warn, '. ')), '(NEW) No room associated with HIS room ID ', roomId);
			ELSE
				UPDATE beds SET id_hl7_patient=@id WHERE id_bed=@bedId;
				SET result = CONCAT(IF(result IS NULL, @prefix, CONCAT(result, '. ')), '(NEW) Bed ID ', @bedId, ' updated with HL7 ID');
			END IF;		
        END IF;
		UPDATE hl7_patients SET date_updated=dateUpdated, room_id=roomId WHERE id_hl7_patient=@id;
    ELSEIF oper = 'DISCHARGE' THEN
		IF ISNULL(@id) THEN
			SET warn = CONCAT(@prefix, 'Forcing patient registration');
			INSERT INTO hl7_patients (his_id, patient_name, birth_date, date_updated)
			VALUES (hisId, patientName, birthDate, dateUpdated);
			SET @id = LAST_INSERT_ID();	
		ELSEIF ISNULL(@room) THEN
			SET warn = CONCAT(@prefix, 'Existing room should not be null');
        ELSE        
			SET @bedId = NULL;
			SELECT id_bed INTO @bedId FROM beds WHERE hl7=@room;
			IF @bedId IS NULL THEN
				SET warn = CONCAT(IF(warn IS NULL, @prefix, CONCAT(warn, '. ')), 'No room associated with HIS room ID ', @room);
			ELSE
				UPDATE beds SET id_hl7_patient=NULL WHERE id_bed=@bedId;
				SET result = CONCAT(@prefix, 'Bed ID ', @bedId, ' cleared from HL7 ID');
			END IF;
		END IF;
		UPDATE hl7_patients SET date_updated=dateUpdated, room_id=NULL WHERE id_hl7_patient=@id;
	ELSEIF oper = 'CANCEL_DISCHARGE' THEN
		IF ISNULL(@id) THEN
			SET warn = CONCAT(@prefix, 'Forcing patient registration');
			INSERT INTO hl7_patients (his_id, patient_name, birth_date, date_updated)
			VALUES (hisId, patientName, birthDate, dateUpdated);
			SET @id = LAST_INSERT_ID();	
		END IF;
		SET @bedId = NULL;
		SELECT id_bed INTO @bedId FROM beds WHERE hl7=roomId;
		IF @bedId IS NULL THEN
			SET warn = CONCAT(IF(warn IS NULL, @prefix, CONCAT(warn, '. ')), 'No room associated with HIS room ID ', roomId);
		ELSE			
			UPDATE beds SET id_hl7_patient=@id WHERE id_bed=@bedId;
			SET result = CONCAT(@prefix, 'Bed ID ', @bedId, ' updated with HL7 ID');
		END IF;
		UPDATE hl7_patients SET date_updated=dateUpdated, room_id=roomId WHERE id_hl7_patient=@id;
	ELSEIF oper = 'UPDATE' THEN
		IF ISNULL(@id) THEN
			SET warn = CONCAT(@prefix, 'Forcing patient registration');
			INSERT INTO hl7_patients (his_id, patient_name, birth_date, date_updated)
			VALUES (hisId, patientName, birthDate, dateUpdated);
			SET @id = LAST_INSERT_ID();	
		END IF;
		IF ISNULL(@room) AND NOT ISNULL(roomId) THEN
			SET warn = CONCAT(IF(warn IS NULL, @prefix, CONCAT(warn, '. ')), 'Updating patient room to ', roomId);
			SET @bedId = NULL;
			SELECT id_bed INTO @bedId FROM beds WHERE hl7=roomId;
			IF @bedId IS NULL THEN
				SET warn = CONCAT(IF(warn IS NULL, @prefix, CONCAT(warn, '. ')), 'No room associated with HIS room ID ', roomId);
			ELSE			
				UPDATE beds SET id_hl7_patient=@id WHERE id_bed=@bedId;
				SET result = CONCAT(@prefix, 'Bed ID ', @bedId, ' updated with HL7 ID');
			END IF;
		END IF;
		SET result = CONCAT(IF(result IS NULL, @prefix, CONCAT(result, '. ')),  'Bed ID ', @bedId, ' patient updated');
		UPDATE hl7_patients SET patient_name=patientName, birth_date=birthDate, date_updated=dateUpdated, room_id=room_id WHERE id_hl7_patient=@id;
	ELSEIF oper = 'SWAP' THEN
		SET @id2 = NULL;
        SET @room2 = NULL;
        SELECT id_hl7_patient, room_id INTO @id2, @room2 FROM hl7_patients WHERE his_id=hisId2;
		SET @prefix = CONCAT('[', oper, ':', IFNULL(hisId, 'NULL'), ':', IFNULL(hisId2, 'NULL'), ':O=', IFNULL(@room, 'NULL'), ':N=', IFNULL(roomId, 'NULL'), ':O2=', IFNULL(@room2, 'NULL'), ':N2=', IFNULL(roomId2, 'NULL'), '] ');
		
		IF ISNULL(@id) THEN
			SET warn = CONCAT(@prefix, 'Forcing patient registration');
			INSERT INTO hl7_patients (his_id, patient_name, birth_date, date_updated)
			VALUES (hisId, patientName, birthDate, dateUpdated);
			SET @id = LAST_INSERT_ID();
		ELSEIF ISNULL(@room) THEN
			SET warn = CONCAT(@prefix, 'Existing room should not be null');
		END IF;	
		IF ISNULL(@id2) THEN
			SET warn = CONCAT(IF(warn IS NULL, @prefix, CONCAT(warn, '. ')), 'Forcing patient 2 registration');
			INSERT INTO hl7_patients (his_id, patient_name, birth_date, date_updated)
			VALUES (hisId2, patientName2, birthDate2, dateUpdated);
			SET @id2 = LAST_INSERT_ID();
		ELSEIF ISNULL(@room2) THEN
			SET warn = CONCAT(IF(warn IS NULL, @prefix, CONCAT(warn, '. ')), 'Existing room 2 should not be null');
		END IF;
		
		SET @bedId = NULL;
		SELECT id_bed INTO @bedId FROM beds WHERE hl7=roomId;
		IF @bedId IS NULL THEN
			SET warn = CONCAT(IF(warn IS NULL, @prefix, CONCAT(warn, '. ')), 'No room associated with HIS room ID ', roomId);
		ELSE			
			UPDATE beds SET id_hl7_patient=@id2 WHERE id_bed=@bedId;
			SET result = CONCAT(@prefix, 'Bed ID ', @bedId, ' updated with HL7 ID ', @id2);
		END IF;
		UPDATE hl7_patients SET date_updated=dateUpdated, room_id=roomId2 WHERE id_hl7_patient=@id;

		SET @bedId = NULL;
		SELECT id_bed INTO @bedId FROM beds WHERE hl7=roomId2;
		IF @bedId IS NULL THEN
			SET warn = CONCAT(IF(warn IS NULL, @prefix, CONCAT(warn, '. ')), 'No room 2 associated with HIS room ID ', roomId2);
		ELSE			
			UPDATE beds SET id_hl7_patient=@id WHERE id_bed=@bedId;
			SET result = CONCAT(IF(result IS NULL, @prefix, CONCAT(result, '. ')),  'Bed ID ', @bedId, ' updated with HL7 ID ', @id);
		END IF;
		UPDATE hl7_patients SET date_updated=dateUpdated, room_id=roomId WHERE id_hl7_patient=@id2;
		
		INSERT INTO hl7_patient_history (id_hl7_patient, date_updated, hl7_message) VALUES (@id2, dateUpdated, hl7Message);
	ELSEIF oper = 'MERGE' THEN
		IF ISNULL(@id) THEN
			SET @msg = CONCAT(@prefix, 'HIS ID NOT REGISTERED!');
			SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = @msg;
		END IF;
		
   		SET @id2 = NULL;
		SELECT id_hl7_patient INTO @id2 FROM hl7_patients WHERE his_id=hisId2;
        IF NOT ISNULL(@id2) THEN
			SET @msg = CONCAT(@prefix, 'NEW HIS ID ALREADY REGISTERED!');
			SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = @msg;
		END IF;
        
        UPDATE hl7_patients SET his_id=hisId2 WHERE his_id=hisId;
		SET result = CONCAT(@prefix, 'HIS ID: ', hisId, ' updated with HIS ID: ', hisId2);
    ELSE
		SET @msg = CONCAT(@prefix, 'UNEXPECTED OPERATION: ', oper);
		SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = @msg;
    END IF;

	INSERT INTO hl7_patient_history (id_hl7_patient, date_updated, hl7_message) VALUES (@id, dateUpdated, hl7Message);
	
END$$
DELIMITER ;

# -- Multitone Mobile Agent
INSERT INTO `handset_models` (`id_handset_model`, `handset_model`) VALUES ('3', 'Mobile');

ALTER TABLE `staff_members` 
ADD COLUMN `password` VARCHAR(45) NULL AFTER `registration`;

DROP VIEW view_staff_members;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_staff_members` AS select `a`.`id_staff_member` AS `id_staff_member`,`a`.`staff_member` AS `staff_member`,`a`.`registration` AS `registration`,`a`.`password` AS `password`,`a`.`pager` AS `pager`,`a`.`card` AS `card`,`a`.`remarks` AS `remarks`,`a`.`last_task` AS `last_task`,`a`.`login_data` AS `login_data`,`a`.`data_label` AS `data_label`,`a`.`timeouts` AS `timeouts`,`a`.`rejections` AS `rejections`,`a`.`calls` AS `calls`,`a`.`login_time` AS `login_time`,`a`.`pause_limit` AS `pause_limit`,`a`.`id_handset_alarm_setup` AS `id_handset_alarm_setup`,`d`.`handset_alarm_setup` AS `handset_alarm_setup`,`a`.`id_centrak_tag` AS `id_centrak_tag`,`e`.`tag` AS `tag`,if((sum(if((`c`.`id_staff_group_type` = 1),1,0)) > 0),1,0) AS `transport`,group_concat(`c`.`staff_group` order by `c`.`staff_group` ASC separator ',') AS `groups`,group_concat(`c`.`id_staff_group` order by `c`.`id_staff_group` ASC separator ',') AS `id_groups`,`g`.`building` AS `building`,`g`.`wing` AS `wing`,`g`.`room` AS `room`,`g`.`bed` AS `bed`,`g`.`beds` AS `beds` from ((((((`staff_members` `a` left join `staff_member_groups` `b` on((`a`.`id_staff_member` = `b`.`id_staff_member`))) left join `staff_groups` `c` on((`b`.`id_staff_group` = `c`.`id_staff_group`))) left join `handset_alarm_setup` `d` on((`a`.`id_handset_alarm_setup` = `d`.`id_handset_alarm_setup`))) left join `centrak_tags` `e` on((`a`.`id_centrak_tag` = `e`.`id_centrak_tag`))) left join `centrak_tag_tracking` `f` on(((`e`.`id_centrak_tag` = `f`.`id_centrak_tag`) and isnull(`f`.`t1`)))) left join `view_beds` `g` on((`f`.`id_bed` = `g`.`id_bed`))) group by `a`.`id_staff_member`,`f`.`id_centrak_tag_tracking` order by `a`.`staff_member`;

# -- add msf_state_reasons
CREATE TABLE `msf_state_reason_types` (
  `id_msf_state_reason_type` INT NOT NULL,
  `msf_state_reason_type` VARCHAR(45) NULL,
  PRIMARY KEY (`id_msf_state_reason_type`),
  UNIQUE INDEX `msf_state_reason_UNIQUE` (`msf_state_reason_type` ASC));
  
INSERT INTO msf_state_reason_types (id_msf_state_reason_type, msf_state_reason_type)
VALUES (0, 'Rejeição'), (1, 'Obstáculo');

CREATE TABLE `msf_state_reasons` (
  `id_msf_state_reason` INT NOT NULL AUTO_INCREMENT,
  `id_msf_state_reason_type` INT NOT NULL,
  `msf_state_reason` VARCHAR(45) NOT NULL,
  PRIMARY KEY (`id_msf_state_reason`),
  UNIQUE INDEX `msf_state_reason_UNIQUE` (`msf_state_reason` ASC),
  INDEX `fk_msf_state_reasons_1_idx` (`id_msf_state_reason_type` ASC),
  CONSTRAINT `fk_msf_state_reasons_1`
    FOREIGN KEY (`id_msf_state_reason_type`)
    REFERENCES `msf_state_reason_types` (`id_msf_state_reason_type`)
    ON DELETE CASCADE
    ON UPDATE CASCADE);

ALTER TABLE `msf_log` 
ADD COLUMN `s0_reason` INT NULL AFTER `task`,
ADD COLUMN `s1_reason` INT NULL AFTER `s0_reason`,
ADD COLUMN `s2_reason` INT NULL AFTER `s1_reason`,
ADD INDEX `fk_msf_log_8_idx` (`s0_reason` ASC),
ADD INDEX `fk_msf_log_9_idx` (`s1_reason` ASC),
ADD INDEX `fk_msf_log_10_idx` (`s2_reason` ASC);
;
ALTER TABLE `msf_log` 
ADD CONSTRAINT `fk_msf_log_8`
  FOREIGN KEY (`s0_reason`)
  REFERENCES `msf_state_reasons` (`id_msf_state_reason`)
  ON DELETE SET NULL
  ON UPDATE CASCADE,
ADD CONSTRAINT `fk_msf_log_9`
  FOREIGN KEY (`s1_reason`)
  REFERENCES `msf_state_reasons` (`id_msf_state_reason`)
  ON DELETE SET NULL
  ON UPDATE CASCADE,
ADD CONSTRAINT `fk_msf_log_10`
  FOREIGN KEY (`s2_reason`)
  REFERENCES `msf_state_reasons` (`id_msf_state_reason`)
  ON DELETE SET NULL
  ON UPDATE CASCADE;

# -- precauções - nome social
CREATE TABLE `transport_precautions` (
  `id_transport_precaution` int(11) NOT NULL AUTO_INCREMENT,
  `enabled` bit(1) NOT NULL DEFAULT b'1',
  `transport_precaution` varchar(45) NOT NULL,
  PRIMARY KEY (`id_transport_precaution`),
  UNIQUE KEY `transport_precaution_UNIQUE` (`transport_precaution`)
) ENGINE=InnoDB DEFAULT CHARSET=latin1;

ALTER TABLE transports 
ADD COLUMN patient_social_name VARCHAR(128) NULL AFTER patient_name,
ADD COLUMN precaution VARCHAR(64) NULL AFTER priority;
UPDATE transports SET precaution = IF(biohazard, "SIM", NULL);
ALTER TABLE transports DROP COLUMN biohazard,
ADD INDEX `transports_precautions` (`precaution` ASC),
ADD INDEX `transports_social_name` (`patient_social_name` ASC);

DROP VIEW view_transports;
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_transports` AS select `a`.`id_transport` AS `id_transport`,`a`.`id_patient` AS `id_patient`,`a`.`id_surgery` AS `id_surgery`,`a`.`patient_name` AS `patient_name`,`a`.`patient_social_name` AS `patient_social_name`,`a`.`requester_name` AS `requester_name`,`b`.`transport_type` AS `transport_type`,`c`.`transport_reason` AS `transport_reason`,`a`.`id_transport_type` AS `id_transport_type`,`a`.`id_transport_reason` AS `id_transport_reason`,`a`.`t0` AS `t0`,`a`.`priority` AS `priority`,`a`.`precaution` AS `precaution`,`es0`.`event_source` AS `t0_event_source`,`a`.`t0_event_source` AS `id_t0_event_source`,`a`.`t0_event_data` AS `t0_event_data`,`a`.`t1` AS `t1`,`es1`.`event_source` AS `t1_event_source`,`a`.`t1_event_source` AS `id_t1_event_source`,`a`.`t1_event_data` AS `t1_event_data`,`a`.`t2` AS `t2`,`es2`.`event_source` AS `t2_event_source`,`a`.`t2_event_source` AS `id_t2_event_source`,`a`.`t2_event_data` AS `t2_event_data`,`a`.`t3` AS `t3`,`es3`.`event_source` AS `t3_event_source`,`a`.`t3_event_source` AS `id_t3_event_source`,`a`.`t3_event_data` AS `t3_event_data`,`a`.`t4` AS `t4`,`es4`.`event_source` AS `t4_event_source`,`a`.`t4_event_source` AS `id_t4_event_source`,`a`.`t4_event_data` AS `t4_event_data`,`a`.`cancel_reason` AS `cancel_reason`,`d`.`id_building` AS `id_building0`,`d`.`building` AS `building0`,`d`.`id_wing` AS `id_wing0`,`d`.`wing` AS `wing0`,`d`.`room` AS `room0`,`d`.`bed` AS `bed0`,`d`.`id_sector` AS `id_sector0`,`d`.`sector` AS `sector0`,`e`.`id_building` AS `id_building1`,`e`.`building` AS `building1`,`e`.`id_wing` AS `id_wing1`,`e`.`wing` AS `wing1`,`e`.`room` AS `room1`,`e`.`bed` AS `bed1`,`e`.`id_sector` AS `id_sector1`,`e`.`sector` AS `sector1`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t0_date`,date_format(from_unixtime((`a`.`t1` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t1_date`,date_format(from_unixtime((`a`.`t2` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t2_date`,date_format(from_unixtime((`a`.`t3` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t3_date`,date_format(from_unixtime((`a`.`t4` / 1000)),'%d/%m/%Y %H:%i:%s') AS `t4_date`,date_format(from_unixtime((`a`.`t0` / 1000)),'%d/%m/%Y') AS `t0_day`,date_format(from_unixtime((`a`.`t0` / 1000)),'%H:%i:%s') AS `t0_time`,if((date_format(from_unixtime((`a`.`t0` / 1000)),'%H:%i:%s') between '07:00:00' and '18:59:59'),0,1) AS `shift`,`a`.`allocation_time` AS `allocation_time`,`a`.`accept_time` AS `accept_time`,`a`.`response_time` AS `response_time`,`a`.`activity_time` AS `activity_time`,`a`.`total_time` AS `total_time`,concat('',sec_to_time(`a`.`allocation_time`)) AS `allocation`,concat('',sec_to_time(`a`.`accept_time`)) AS `accept`,concat('',sec_to_time(`a`.`response_time`)) AS `response`,concat('',sec_to_time(`a`.`activity_time`)) AS `activity`,concat('',sec_to_time(`a`.`total_time`)) AS `total`,`a`.`handsets` AS `handsets`,`a`.`handset_attendances` AS `handset_attendances`,`a`.`remarks` AS `remarks`,`sg`.`staff_group` AS `staff_group`,`sg`.`id_staff_group` AS `id_staff_group` from ((((((((((`transports` `a` join `transport_types` `b` on((`a`.`id_transport_type` = `b`.`id_transport_type`))) join `transport_reasons` `c` on((`a`.`id_transport_reason` = `c`.`id_transport_reason`))) join `view_beds` `d` on((`a`.`id_bed0` = `d`.`id_bed`))) join `view_beds` `e` on((`a`.`id_bed1` = `e`.`id_bed`))) join `event_sources` `es0` on((`a`.`t0_event_source` = `es0`.`id_event_source`))) left join `staff_groups` `sg` on((`sg`.`id_staff_group` = `a`.`id_staff_group`))) left join `event_sources` `es1` on((`a`.`t1_event_source` = `es1`.`id_event_source`))) left join `event_sources` `es2` on((`a`.`t2_event_source` = `es2`.`id_event_source`))) left join `event_sources` `es3` on((`a`.`t3_event_source` = `es3`.`id_event_source`))) left join `event_sources` `es4` on((`a`.`t4_event_source` = `es4`.`id_event_source`)));
 

# --- TABELA GLOBAL DE CONFIGURA��ES DOS M�DULOS WEB ---
CREATE TABLE IF NOT EXISTS painel_configuracoes (
  modulo VARCHAR(50) PRIMARY KEY,
  dados LONGTEXT,
  modificado_em TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
