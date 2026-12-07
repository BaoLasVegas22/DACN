package com.jobconnect.recruitment.repository;

import java.sql.*;
import java.time.Instant;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class RecruitmentRepository {
 private final JdbcTemplate jdbc;
 public RecruitmentRepository(JdbcTemplate jdbc) { this.jdbc=jdbc; }
 public List<Map<String,Object>> list(String sql, Object... args) {
  var rows=jdbc.queryForList(sql,args);
  rows.forEach(row -> row.replaceAll((key,value) -> value instanceof Timestamp stamp ? stamp.toInstant().toString() : value instanceof java.time.LocalDateTime time ? time.toInstant(java.time.ZoneOffset.UTC).toString() : (Set.of("hasPdf","hasResume","isDefault","isRead","verified","published","cvRequired","searchable","jobAlerts","active","enabled","aiConsent").contains(key) && value instanceof Number n ? n.intValue()!=0 : value)));
  return rows;
 }
 public Optional<Map<String,Object>> find(String sql,Object... args) { return list(sql,args).stream().findFirst(); }
 public int update(String sql,Object...args) { return jdbc.update(sql,args); }
 public long insert(String sql,Object...args) {
  var key=new GeneratedKeyHolder();
  jdbc.update(connection -> {
   var statement=connection.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS);
   for(int i=0;i<args.length;i++)statement.setObject(i+1,args[i] instanceof Instant time ? Timestamp.from(time) : args[i]);
   return statement;
  },key);
  return Objects.requireNonNull(key.getKey()).longValue();
 }
}
