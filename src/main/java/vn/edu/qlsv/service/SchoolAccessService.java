package vn.edu.qlsv.service;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.*;
import vn.edu.qlsv.dao.*;
import vn.edu.qlsv.model.*;
import vn.edu.qlsv.util.CsvExporter;

/** Cổng truy cập dữ liệu cho GUI. Kiểm tra quyền từ CSDL cho mỗi thao tác. */
public class SchoolAccessService {
    private final User actor;
    private final AuthService auth;
    private final SchoolRepository repository;
    public SchoolAccessService(User actor, AuthService auth, SchoolRepository repository) {
        this.actor = actor; this.auth = auth; this.repository = repository;
    }
    public Map<EntityType, List<DataRow>> snapshot() throws SQLException {
        User current = auth.current(actor);
        if (current.isAdmin()) return repository.snapshot();
        return Map.of(EntityType.PLAN, repository.findMyCourses(current.id()));
    }
    public void save(EntityType type, Long id, Map<String, Object> values) throws SQLException {
        auth.requireAdmin(actor); new SchoolService(repository).save(type, id, values);
    }
    public DataRow profile() throws SQLException {
        User current = auth.current(actor);
        return repository.findMyProfile(current.id());
    }
    public void delete(EntityType type, long id) throws SQLException {
        auth.requireAdmin(actor); repository.delete(type, id);
    }
    public void exportCsv(EntityType type, List<DataRow> rows, Path destination) throws SQLException, IOException {
        auth.requireAdmin(actor); CsvExporter.write(type, rows, destination);
    }
}
