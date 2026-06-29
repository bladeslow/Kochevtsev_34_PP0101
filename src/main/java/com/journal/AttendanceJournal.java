package com.journal;

import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.plaf.FontUIResource;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.Enumeration;

public class AttendanceJournal extends JFrame {

    private static final String DB_URL = "jdbc:postgresql://localhost:5432/attendance_journal";
    private static final String DB_USER = "journal_user";
    private static final String DB_PASSWORD = "123456";

    private static final Color PRIMARY = new Color(88, 101, 242);
    private static final Color BG = new Color(246, 248, 250);
    private static final Color CARD_BG = Color.WHITE;
    private static final Color BORDER = new Color(222, 226, 230);
    private static final Color TEXT_SECONDARY = new Color(108, 117, 125);
    private static final Color SUCCESS = new Color(46, 160, 67);
    private static final Color WARNING = new Color(255, 193, 7);
    private static final Color DANGER = new Color(237, 66, 69);

    private JTabbedPane tabbedPane;
    private JTable studentTable, groupTable, subjectTable, lessonTable, attendanceTable;
    private DefaultTableModel studentModel, groupModel, subjectModel, lessonModel, attendanceModel;
    private JComboBox<String> groupCombo, subjectCombo, lessonCombo;
    private JComboBox<String> groupComboLesson;
    private JTextField studentNameField, studentEmailField, studentPhoneField;
    private JTextField groupNameField;
    private JTextField subjectNameField, subjectTeacherField;
    private JTextField lessonDateField, lessonTopicField;
    private JComboBox<String> lessonTypeCombo;
    private JLabel statusLabel;

    private JLabel cardStudents, cardGroups, cardSubjects, cardLessons;
    private JPanel groupsDataPanel;
    private JPanel chartCanvas;

    private int currentLessonId = -1;

    public AttendanceJournal() {
        setTitle("Электронный журнал посещаемости");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1300, 850);
        setLocationRelativeTo(null);

        try {
            FlatLightLaf.setup();
            SwingUtilities.updateComponentTreeUI(this);

            UIManager.put("Button.arc", 8);
            UIManager.put("Component.arc", 8);
            UIManager.put("TextComponent.arc", 8);
            UIManager.put("Table.arc", 8);
            UIManager.put("TabbedPane.arc", 8);
            UIManager.put("TabbedPane.contentBorderInsets", new Insets(0, 0, 0, 0));
            UIManager.put("TabbedPane.tabInsets", new Insets(8, 16, 8, 16));

            setUIFont(new FontUIResource("Segoe UI", Font.PLAIN, 13));

        } catch (Exception e) {
            e.printStackTrace();
        }

        if (!checkDatabaseConnection()) {
            JOptionPane.showMessageDialog(this,
                    "Ошибка подключения к базе данных!\n" +
                            "Проверьте настройки в DB_URL, DB_USER, DB_PASSWORD",
                    "Ошибка", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }

        setLayout(new BorderLayout());
        add(createHeader(), BorderLayout.NORTH);
        add(createTabbedPane(), BorderLayout.CENTER);
        add(createStatusBar(), BorderLayout.SOUTH);

        SwingUtilities.updateComponentTreeUI(this);

        refreshAllTables();
        updateStatus("Готов к работе");

        setVisible(true);
    }

    private static void setUIFont(FontUIResource f) {
        Enumeration<Object> keys = UIManager.getDefaults().keys();
        while (keys.hasMoreElements()) {
            Object key = keys.nextElement();
            Object value = UIManager.get(key);
            if (value instanceof FontUIResource) {
                UIManager.put(key, f);
            }
        }
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PRIMARY);
        header.setPreferredSize(new Dimension(0, 65));
        header.setBorder(BorderFactory.createEmptyBorder(10, 25, 10, 25));

        JLabel title = new JLabel("Электронный журнал посещаемости");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(Color.WHITE);
        header.add(title, BorderLayout.WEST);

        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        rightPanel.setOpaque(false);

        JButton refreshBtn = createButton("Обновить", new Color(255, 255, 255, 40));
        refreshBtn.addActionListener(e -> {
            refreshAllTables();
            updateStatus("Данные обновлены");
            updateStatistics();
        });
        rightPanel.add(refreshBtn);

        header.add(rightPanel, BorderLayout.EAST);
        return header;
    }

    private JTabbedPane createTabbedPane() {
        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Segoe UI", Font.BOLD, 13));
        tabbedPane.setBackground(BG);
        tabbedPane.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));

        tabbedPane.addTab("Студенты", createStudentsPanel());
        tabbedPane.addTab("Группы", createGroupsPanel());
        tabbedPane.addTab("Предметы", createSubjectsPanel());
        tabbedPane.addTab("Занятия", createLessonsPanel());
        tabbedPane.addTab("Посещаемость", createAttendancePanel());
        tabbedPane.addTab("Статистика", createStatisticsPanel());

        return tabbedPane;
    }

    private JPanel createStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(new Color(240, 242, 245));
        bar.setPreferredSize(new Dimension(0, 28));
        bar.setBorder(BorderFactory.createEmptyBorder(3, 15, 3, 15));

        statusLabel = new JLabel("Готов к работе");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLabel.setForeground(TEXT_SECONDARY);
        bar.add(statusLabel, BorderLayout.WEST);

        return bar;
    }

    private JButton createButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setOpaque(true);

        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                btn.setBackground(bg.darker());
            }
            public void mouseExited(MouseEvent e) {
                btn.setBackground(bg);
            }
        });
        return btn;
    }

    private JButton createDangerButton(String text) {
        Color danger = new Color(220, 53, 69);
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setBackground(danger);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setOpaque(true);

        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                btn.setBackground(danger.darker());
            }
            public void mouseExited(MouseEvent e) {
                btn.setBackground(danger);
            }
        });
        return btn;
    }

    private JTextField createField() {
        JTextField field = new JTextField();
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(206, 212, 218), 1),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));
        field.setBackground(Color.WHITE);
        return field;
    }

    private JComboBox<String> createCombo() {
        JComboBox<String> combo = new JComboBox<>();
        combo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        combo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(206, 212, 218), 1),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)
        ));
        combo.setBackground(Color.WHITE);
        return combo;
    }

    private JPanel createCard(String title) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 226, 230), 1),
                BorderFactory.createEmptyBorder(15, 15, 15, 15)
        ));

        if (title != null) {
            JLabel label = new JLabel(title);
            label.setFont(new Font("Segoe UI", Font.BOLD, 14));
            label.setForeground(new Color(33, 37, 41));
            label.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
            card.add(label, BorderLayout.NORTH);
        }
        return card;
    }

    private JTable createTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setRowHeight(32);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setBackground(Color.WHITE);
        table.setSelectionBackground(new Color(232, 236, 248));
        table.setSelectionForeground(new Color(33, 37, 41));
        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);

        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 13));
        header.setBackground(new Color(240, 242, 245));
        header.setForeground(new Color(33, 37, 41));
        header.setReorderingAllowed(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 1, 0));

        return table;
    }

    private void updateStatus(String msg) {
        if (statusLabel != null) {
            statusLabel.setText(msg);
        }
    }

    private boolean checkDatabaseConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    private Connection getConnection() throws SQLException {
        try {
            Class.forName("org.postgresql.Driver");
            return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
        } catch (ClassNotFoundException e) {
            throw new SQLException("PostgreSQL JDBC Driver не найден!", e);
        }
    }

    private int getNextAvailableId(String tableName, String idColumn) {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {

            String query = "SELECT " + idColumn + " FROM " + tableName + " ORDER BY " + idColumn;
            ResultSet rs = stmt.executeQuery(query);

            int expectedId = 1;
            while (rs.next()) {
                int currentId = rs.getInt(1);
                if (currentId != expectedId) {
                    return expectedId;
                }
                expectedId++;
            }
            return expectedId;

        } catch (SQLException e) {
            e.printStackTrace();
            return -1;
        }
    }

    private JPanel createStudentsPanel() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        panel.setBackground(BG);
        panel.setOpaque(true);

        JPanel card = createCard("Добавить студента");
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(CARD_BG);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        form.add(new JLabel("ФИО:"), gbc);
        gbc.gridx = 1;
        studentNameField = createField();
        studentNameField.setPreferredSize(new Dimension(200, 32));
        form.add(studentNameField, gbc);

        gbc.gridx = 2;
        form.add(new JLabel("Группа:"), gbc);
        gbc.gridx = 3;
        groupCombo = createCombo();
        groupCombo.setPreferredSize(new Dimension(150, 32));
        loadGroupsToCombo(groupCombo);
        form.add(groupCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        form.add(new JLabel("Email:"), gbc);
        gbc.gridx = 1;
        studentEmailField = createField();
        studentEmailField.setPreferredSize(new Dimension(200, 32));
        form.add(studentEmailField, gbc);

        gbc.gridx = 2;
        form.add(new JLabel("Телефон:"), gbc);
        gbc.gridx = 3;
        studentPhoneField = createField();
        studentPhoneField.setPreferredSize(new Dimension(150, 32));
        form.add(studentPhoneField, gbc);

        gbc.gridx = 4; gbc.gridy = 1;
        JButton addBtn = createButton("Добавить студента", PRIMARY);
        addBtn.addActionListener(e -> addStudent());
        form.add(addBtn, gbc);

        card.add(form, BorderLayout.CENTER);
        panel.add(card, BorderLayout.NORTH);

        JPanel tableCard = createCard("Список студентов");
        String[] cols = {"ID", "ФИО", "Группа", "Email", "Телефон"};
        studentModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) { return false; }
        };
        studentTable = createTable(studentModel);
        studentTable.setAutoCreateRowSorter(true);
        studentTable.getColumnModel().getColumn(0).setMaxWidth(60);
        tableCard.add(new JScrollPane(studentTable), BorderLayout.CENTER);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnPanel.setBackground(CARD_BG);
        JButton delBtn = createDangerButton("Удалить выбранных");
        delBtn.addActionListener(e -> deleteStudents());
        btnPanel.add(delBtn);

        tableCard.add(btnPanel, BorderLayout.SOUTH);

        panel.add(tableCard, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createGroupsPanel() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        panel.setBackground(BG);
        panel.setOpaque(true);

        JPanel card = createCard("Добавить группу");
        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        form.setBackground(CARD_BG);
        form.add(new JLabel("Название группы:"));
        groupNameField = createField();
        groupNameField.setPreferredSize(new Dimension(250, 32));
        form.add(groupNameField);
        JButton addBtn = createButton("Добавить группу", PRIMARY);
        addBtn.addActionListener(e -> addGroup());
        form.add(addBtn);
        card.add(form, BorderLayout.CENTER);
        panel.add(card, BorderLayout.NORTH);

        JPanel tableCard = createCard("Список групп");
        String[] cols = {"ID", "Название группы"};
        groupModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) { return false; }
        };
        groupTable = createTable(groupModel);
        groupTable.setAutoCreateRowSorter(true);
        groupTable.getColumnModel().getColumn(0).setMaxWidth(60);
        tableCard.add(new JScrollPane(groupTable), BorderLayout.CENTER);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnPanel.setBackground(CARD_BG);
        JButton delBtn = createDangerButton("Удалить выбранные");
        delBtn.addActionListener(e -> deleteGroups());
        btnPanel.add(delBtn);

        tableCard.add(btnPanel, BorderLayout.SOUTH);

        panel.add(tableCard, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createSubjectsPanel() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        panel.setBackground(BG);
        panel.setOpaque(true);

        JPanel card = createCard("Добавить предмет");
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(CARD_BG);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        form.add(new JLabel("Название:"), gbc);
        gbc.gridx = 1;
        subjectNameField = createField();
        subjectNameField.setPreferredSize(new Dimension(250, 32));
        form.add(subjectNameField, gbc);

        gbc.gridx = 2;
        form.add(new JLabel("Преподаватель:"), gbc);
        gbc.gridx = 3;
        subjectTeacherField = createField();
        subjectTeacherField.setPreferredSize(new Dimension(250, 32));
        form.add(subjectTeacherField, gbc);

        gbc.gridx = 4;
        JButton addBtn = createButton("Добавить предмет", PRIMARY);
        addBtn.addActionListener(e -> addSubject());
        form.add(addBtn, gbc);

        card.add(form, BorderLayout.CENTER);
        panel.add(card, BorderLayout.NORTH);

        JPanel tableCard = createCard("Список предметов");
        String[] cols = {"ID", "Название", "Преподаватель"};
        subjectModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) { return false; }
        };
        subjectTable = createTable(subjectModel);
        subjectTable.setAutoCreateRowSorter(true);
        subjectTable.getColumnModel().getColumn(0).setMaxWidth(60);
        tableCard.add(new JScrollPane(subjectTable), BorderLayout.CENTER);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnPanel.setBackground(CARD_BG);
        JButton delBtn = createDangerButton("Удалить выбранные");
        delBtn.addActionListener(e -> deleteSubjects());
        btnPanel.add(delBtn);

        tableCard.add(btnPanel, BorderLayout.SOUTH);

        panel.add(tableCard, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createLessonsPanel() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        panel.setBackground(BG);
        panel.setOpaque(true);

        JPanel card = createCard("Добавить занятие");
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(CARD_BG);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        form.add(new JLabel("Группа:"), gbc);
        gbc.gridx = 1;
        groupComboLesson = createCombo();
        groupComboLesson.setPreferredSize(new Dimension(150, 32));
        loadGroupsToCombo(groupComboLesson);
        form.add(groupComboLesson, gbc);

        gbc.gridx = 2;
        form.add(new JLabel("Предмет:"), gbc);
        gbc.gridx = 3;
        subjectCombo = createCombo();
        subjectCombo.setPreferredSize(new Dimension(150, 32));
        loadSubjectsToCombo(subjectCombo);
        form.add(subjectCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        form.add(new JLabel("Дата:"), gbc);
        gbc.gridx = 1;
        lessonDateField = createField();
        lessonDateField.setText(LocalDate.now().toString());
        lessonDateField.setPreferredSize(new Dimension(130, 32));
        form.add(lessonDateField, gbc);

        gbc.gridx = 2;
        form.add(new JLabel("Тип:"), gbc);
        gbc.gridx = 3;
        lessonTypeCombo = createCombo();
        lessonTypeCombo.setPreferredSize(new Dimension(130, 32));
        lessonTypeCombo.addItem("лекция");
        lessonTypeCombo.addItem("практика");
        lessonTypeCombo.addItem("лабораторная");
        form.add(lessonTypeCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        form.add(new JLabel("Тема:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 3;
        lessonTopicField = createField();
        lessonTopicField.setPreferredSize(new Dimension(400, 32));
        form.add(lessonTopicField, gbc);

        gbc.gridx = 4; gbc.gridy = 2; gbc.gridwidth = 1;
        JButton addBtn = createButton("Добавить занятие", PRIMARY);
        addBtn.addActionListener(e -> {
            String g = (String) groupComboLesson.getSelectedItem();
            String s = (String) subjectCombo.getSelectedItem();
            addLesson(g, s);
        });
        form.add(addBtn, gbc);

        card.add(form, BorderLayout.CENTER);
        panel.add(card, BorderLayout.NORTH);

        JPanel tableCard = createCard("Список занятий");
        String[] cols = {"ID", "Группа", "Предмет", "Дата", "Тема", "Тип"};
        lessonModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) { return false; }
        };
        lessonTable = createTable(lessonModel);
        lessonTable.setAutoCreateRowSorter(true);
        lessonTable.getColumnModel().getColumn(0).setMaxWidth(60);
        tableCard.add(new JScrollPane(lessonTable), BorderLayout.CENTER);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnPanel.setBackground(CARD_BG);
        JButton delBtn = createDangerButton("Удалить выбранные");
        delBtn.addActionListener(e -> deleteLessons());
        btnPanel.add(delBtn);

        tableCard.add(btnPanel, BorderLayout.SOUTH);

        panel.add(tableCard, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createAttendancePanel() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        panel.setBackground(BG);
        panel.setOpaque(true);

        JPanel topCard = createCard(null);
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 5));
        top.setBackground(CARD_BG);
        top.add(new JLabel("Выберите занятие:"));
        lessonCombo = createCombo();
        lessonCombo.setPreferredSize(new Dimension(350, 32));
        loadLessonsToCombo(lessonCombo);
        lessonCombo.addActionListener(e -> loadAttendance());
        top.add(lessonCombo);
        JButton loadBtn = createButton("Загрузить", PRIMARY);
        loadBtn.addActionListener(e -> loadAttendance());
        top.add(loadBtn);
        topCard.add(top, BorderLayout.CENTER);
        panel.add(topCard, BorderLayout.NORTH);

        JPanel tableCard = createCard("Отметка посещаемости");
        String[] cols = {"ID", "ФИО", "Статус", "Причина"};
        attendanceModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return col == 2 || col == 3;
            }
        };
        attendanceTable = createTable(attendanceModel);
        attendanceTable.setAutoCreateRowSorter(true);
        attendanceTable.getColumnModel().getColumn(0).setMaxWidth(60);

        JComboBox<String> statusCombo = new JComboBox<>(new String[]{"Присутствовал", "Отсутствовал"});
        statusCombo.setBackground(Color.WHITE);
        attendanceTable.getColumnModel().getColumn(2).setCellEditor(
                new DefaultCellEditor(statusCombo)
        );
        tableCard.add(new JScrollPane(attendanceTable), BorderLayout.CENTER);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnPanel.setBackground(CARD_BG);
        JButton saveBtn = createButton("Сохранить изменения", new Color(40, 167, 69));
        saveBtn.addActionListener(e -> saveAttendance());
        btnPanel.add(saveBtn);
        tableCard.add(btnPanel, BorderLayout.SOUTH);

        panel.add(tableCard, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createStatisticsPanel() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        panel.setBackground(BG);
        panel.setOpaque(true);

        JPanel topCard = createCard(null);
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(CARD_BG);
        top.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));

        JLabel titleLabel = new JLabel("Статистика посещаемости");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        titleLabel.setForeground(new Color(33, 37, 41));
        top.add(titleLabel, BorderLayout.WEST);

        JButton refreshBtn = createButton("Обновить", PRIMARY);
        refreshBtn.addActionListener(e -> {
            updateStatistics();
            updateStatus("Статистика обновлена");
        });
        top.add(refreshBtn, BorderLayout.EAST);

        topCard.add(top, BorderLayout.CENTER);
        panel.add(topCard, BorderLayout.NORTH);

        JPanel centerPanel = new JPanel(new BorderLayout(15, 15));
        centerPanel.setBackground(BG);
        centerPanel.setOpaque(true);

        JPanel cardsPanel = new JPanel(new GridLayout(1, 4, 15, 0));
        cardsPanel.setBackground(BG);
        cardsPanel.setOpaque(true);
        cardsPanel.add(createStatCard("Студентов", "0", PRIMARY));
        cardsPanel.add(createStatCard("Групп", "0", SUCCESS));
        cardsPanel.add(createStatCard("Предметов", "0", WARNING));
        cardsPanel.add(createStatCard("Занятий", "0", DANGER));
        centerPanel.add(cardsPanel, BorderLayout.NORTH);

        JPanel bottomPanel = new JPanel(new GridLayout(1, 2, 15, 0));
        bottomPanel.setBackground(BG);
        bottomPanel.setOpaque(true);

        JPanel groupsCard = createCard("Статистика по группам");
        groupsCard.setPreferredSize(new Dimension(0, 320));

        groupsDataPanel = new JPanel();
        groupsDataPanel.setLayout(new BoxLayout(groupsDataPanel, BoxLayout.Y_AXIS));
        groupsDataPanel.setBackground(CARD_BG);
        groupsDataPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JScrollPane groupsScroll = new JScrollPane(groupsDataPanel);
        groupsScroll.setBorder(null);
        groupsScroll.setBackground(CARD_BG);
        groupsScroll.getVerticalScrollBar().setUnitIncrement(16);
        groupsCard.add(groupsScroll, BorderLayout.CENTER);

        JPanel chartCard = createCard("График посещаемости");
        chartCard.setPreferredSize(new Dimension(0, 320));

        chartCanvas = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                drawChart(g);
            }
        };
        chartCanvas.setBackground(Color.WHITE);
        chartCanvas.setPreferredSize(new Dimension(400, 280));
        chartCanvas.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        chartCard.add(chartCanvas, BorderLayout.CENTER);

        bottomPanel.add(groupsCard);
        bottomPanel.add(chartCard);

        centerPanel.add(bottomPanel, BorderLayout.CENTER);
        panel.add(centerPanel, BorderLayout.CENTER);

        updateStatistics();

        return panel;
    }

    private JPanel createStatCard(String label, String value, Color color) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 226, 230), 1),
                BorderFactory.createEmptyBorder(15, 15, 15, 15)
        ));
        card.setPreferredSize(new Dimension(0, 100));

        JPanel colorBar = new JPanel();
        colorBar.setBackground(color);
        colorBar.setPreferredSize(new Dimension(0, 4));
        card.add(colorBar, BorderLayout.NORTH);

        JPanel content = new JPanel(new GridBagLayout());
        content.setBackground(Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(2, 5, 2, 5);

        JLabel valueLabel = new JLabel(value);
        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 32));
        valueLabel.setForeground(color);
        gbc.gridx = 0; gbc.gridy = 0;
        content.add(valueLabel, gbc);

        JLabel nameLabel = new JLabel(label);
        nameLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        nameLabel.setForeground(new Color(108, 117, 125));
        gbc.gridx = 0; gbc.gridy = 1;
        content.add(nameLabel, gbc);

        card.add(content, BorderLayout.CENTER);

        if (label.equals("Студентов")) cardStudents = valueLabel;
        else if (label.equals("Групп")) cardGroups = valueLabel;
        else if (label.equals("Предметов")) cardSubjects = valueLabel;
        else if (label.equals("Занятий")) cardLessons = valueLabel;

        return card;
    }

    private void updateStatistics() {
        try (Connection conn = getConnection()) {
            String query = "SELECT " +
                    "(SELECT COUNT(*) FROM students) as students, " +
                    "(SELECT COUNT(*) FROM groups) as groups, " +
                    "(SELECT COUNT(*) FROM subjects) as subjects, " +
                    "(SELECT COUNT(*) FROM lessons) as lessons";
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(query)) {
                if (rs.next()) {
                    if (cardStudents != null) cardStudents.setText(String.valueOf(rs.getInt("students")));
                    if (cardGroups != null) cardGroups.setText(String.valueOf(rs.getInt("groups")));
                    if (cardSubjects != null) cardSubjects.setText(String.valueOf(rs.getInt("subjects")));
                    if (cardLessons != null) cardLessons.setText(String.valueOf(rs.getInt("lessons")));
                }
            }

            if (groupsDataPanel != null) {
                groupsDataPanel.removeAll();

                String groupQuery = "SELECT g.name, " +
                        "COUNT(DISTINCT s.id) as students, " +
                        "COUNT(DISTINCT l.id) as lessons, " +
                        "ROUND(CAST(SUM(CASE WHEN a.status = true THEN 1 ELSE 0 END) AS NUMERIC) / " +
                        "NULLIF(COUNT(a.id), 0) * 100, 2) as rate " +
                        "FROM groups g " +
                        "LEFT JOIN students s ON g.id = s.group_id " +
                        "LEFT JOIN lessons l ON g.id = l.group_id " +
                        "LEFT JOIN attendance a ON s.id = a.student_id " +
                        "GROUP BY g.id, g.name " +
                        "ORDER BY g.name";

                try (Statement stmt = conn.createStatement();
                     ResultSet rs = stmt.executeQuery(groupQuery)) {

                    boolean hasData = false;
                    while (rs.next()) {
                        hasData = true;
                        String groupName = rs.getString("name");
                        int students = rs.getInt("students");
                        int lessons = rs.getInt("lessons");
                        double rate = rs.getDouble("rate");

                        JPanel groupItem = new JPanel(new BorderLayout());
                        groupItem.setBackground(CARD_BG);
                        groupItem.setBorder(BorderFactory.createCompoundBorder(
                                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(222, 226, 230)),
                                BorderFactory.createEmptyBorder(8, 5, 8, 5)
                        ));
                        groupItem.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
                        groupItem.setAlignmentX(Component.LEFT_ALIGNMENT);

                        JLabel nameLabel = new JLabel(groupName);
                        nameLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
                        nameLabel.setForeground(new Color(33, 37, 41));
                        groupItem.add(nameLabel, BorderLayout.WEST);

                        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
                        rightPanel.setBackground(CARD_BG);

                        JLabel infoLabel = new JLabel(students + " студ. | " + lessons + " зан.");
                        infoLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                        infoLabel.setForeground(new Color(108, 117, 125));
                        rightPanel.add(infoLabel);

                        String rateText = rate > 0 ? String.format("%.1f%%", rate) : "Н/Д";
                        Color rateColor = rate >= 80 ? SUCCESS :
                                rate >= 60 ? WARNING :
                                        DANGER;

                        JLabel rateLabel = new JLabel(rateText);
                        rateLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
                        rateLabel.setForeground(rateColor);
                        rightPanel.add(rateLabel);

                        JPanel progressBar = new JPanel() {
                            @Override
                            protected void paintComponent(Graphics g) {
                                super.paintComponent(g);
                                Graphics2D g2d = (Graphics2D) g.create();
                                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                                int width = getWidth();
                                int height = getHeight();
                                int progress = rate > 0 ? (int) Math.min(rate, 100) : 0;

                                g2d.setColor(new Color(240, 242, 245));
                                g2d.fillRoundRect(0, 0, width, height, 4, 4);

                                Color progressColor = rate >= 80 ? SUCCESS :
                                        rate >= 60 ? WARNING :
                                                DANGER;
                                g2d.setColor(progressColor);
                                g2d.fillRoundRect(0, 0, (int)(width * progress / 100.0), height, 4, 4);

                                g2d.dispose();
                            }
                        };
                        progressBar.setPreferredSize(new Dimension(80, 8));
                        progressBar.setBackground(new Color(240, 242, 245));
                        progressBar.setOpaque(true);
                        rightPanel.add(progressBar);

                        groupItem.add(rightPanel, BorderLayout.EAST);
                        groupsDataPanel.add(groupItem);
                    }

                    if (!hasData) {
                        JLabel emptyLabel = new JLabel("Нет данных для отображения");
                        emptyLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
                        emptyLabel.setForeground(new Color(108, 117, 125));
                        emptyLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
                        groupsDataPanel.add(emptyLabel);
                    }
                }

                groupsDataPanel.revalidate();
                groupsDataPanel.repaint();
            }

            if (chartCanvas != null) {
                chartCanvas.repaint();
            }

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this,
                    "Ошибка загрузки статистики: " + e.getMessage(),
                    "Ошибка", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void drawChart(Graphics g) {
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int width = chartCanvas.getWidth();
        int height = chartCanvas.getHeight();
        int padding = 40;
        int chartWidth = width - padding * 2;
        int chartHeight = height - padding * 2;

        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, width, height);

        try (Connection conn = getConnection()) {
            String query = "SELECT g.name, " +
                    "ROUND(CAST(SUM(CASE WHEN a.status = true THEN 1 ELSE 0 END) AS NUMERIC) / " +
                    "NULLIF(COUNT(a.id), 0) * 100, 2) as rate " +
                    "FROM groups g " +
                    "LEFT JOIN students s ON g.id = s.group_id " +
                    "LEFT JOIN attendance a ON s.id = a.student_id " +
                    "GROUP BY g.id, g.name " +
                    "HAVING COUNT(a.id) > 0 " +
                    "ORDER BY rate DESC";

            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(query)) {

                java.util.List<String> names = new java.util.ArrayList<>();
                java.util.List<Double> rates = new java.util.ArrayList<>();

                while (rs.next()) {
                    names.add(rs.getString("name"));
                    rates.add(rs.getDouble("rate"));
                }

                if (names.isEmpty()) {
                    g2d.setColor(new Color(108, 117, 125));
                    g2d.setFont(new Font("Segoe UI", Font.PLAIN, 14));
                    String msg = "Нет данных для построения графика";
                    int msgWidth = g2d.getFontMetrics().stringWidth(msg);
                    g2d.drawString(msg, (width - msgWidth) / 2, height / 2);
                    g2d.dispose();
                    return;
                }

                int barWidth = Math.min(50, chartWidth / names.size() - 10);
                int maxBarHeight = chartHeight - 30;

                g2d.setColor(new Color(200, 200, 200));
                g2d.drawLine(padding, padding, padding, height - padding);
                g2d.drawLine(padding, height - padding, width - padding, height - padding);

                g2d.setColor(new Color(108, 117, 125));
                g2d.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                for (int i = 0; i <= 5; i++) {
                    int y = height - padding - (i * maxBarHeight / 5);
                    g2d.drawString(i * 20 + "%", 5, y + 4);
                    g2d.setColor(new Color(240, 242, 245));
                    g2d.drawLine(padding, y, width - padding, y);
                    g2d.setColor(new Color(108, 117, 125));
                }

                int x = padding + (chartWidth - names.size() * (barWidth + 8)) / 2 + 4;

                for (int i = 0; i < names.size(); i++) {
                    double rate = rates.get(i);
                    int barHeight = (int) (rate / 100 * maxBarHeight);
                    int y = height - padding - barHeight;

                    Color barColor = rate >= 80 ? SUCCESS :
                            rate >= 60 ? WARNING :
                                    DANGER;
                    g2d.setColor(barColor);
                    g2d.fillRoundRect(x, y, barWidth, barHeight, 4, 4);

                    g2d.setColor(new Color(33, 37, 41));
                    g2d.setFont(new Font("Segoe UI", Font.BOLD, 10));
                    String valueText = String.format("%.1f%%", rate);
                    int textWidth = g2d.getFontMetrics().stringWidth(valueText);
                    g2d.drawString(valueText, x + (barWidth - textWidth) / 2, y - 5);

                    g2d.setColor(new Color(108, 117, 125));
                    g2d.setFont(new Font("Segoe UI", Font.PLAIN, 9));
                    String name = names.get(i);
                    if (name.length() > 8) name = name.substring(0, 7) + ".";
                    int nameWidth = g2d.getFontMetrics().stringWidth(name);
                    g2d.drawString(name, x + (barWidth - nameWidth) / 2, height - padding + 15);

                    x += barWidth + 8;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            g2d.setColor(DANGER);
            g2d.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            g2d.drawString("Ошибка загрузки данных", 50, height / 2);
        }

        g2d.dispose();
    }

    private void loadGroupsToCombo(JComboBox<String> combo) {
        if (combo == null) return;
        combo.removeAllItems();
        String query = "SELECT name FROM groups ORDER BY name";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                combo.addItem(rs.getString("name"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void loadSubjectsToCombo(JComboBox<String> combo) {
        if (combo == null) return;
        combo.removeAllItems();
        String query = "SELECT name FROM subjects ORDER BY name";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                combo.addItem(rs.getString("name"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void loadLessonsToCombo(JComboBox<String> combo) {
        if (combo == null) return;
        combo.removeAllItems();
        String query = "SELECT l.id, g.name as group_name, s.name as subject_name, l.date " +
                "FROM lessons l JOIN groups g ON l.group_id = g.id " +
                "JOIN subjects s ON l.subject_id = s.id ORDER BY l.date DESC";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                combo.addItem(rs.getInt("id") + " - " + rs.getString("group_name") +
                        " - " + rs.getString("subject_name") + " (" + rs.getDate("date") + ")");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private int getGroupIdByName(String name) {
        String query = "SELECT id FROM groups WHERE name = ?";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setString(1, name);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) return rs.getInt("id");
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }

    private int getSubjectIdByName(String name) {
        String query = "SELECT id FROM subjects WHERE name = ?";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setString(1, name);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) return rs.getInt("id");
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }

    private void addStudent() {
        String name = studentNameField.getText().trim();
        String group = (String) groupCombo.getSelectedItem();
        if (name.isEmpty() || group == null) {
            JOptionPane.showMessageDialog(this, "Заполните ФИО и выберите группу!", "Ошибка", JOptionPane.ERROR_MESSAGE);
            return;
        }
        int groupId = getGroupIdByName(group);
        if (groupId == -1) return;

        int newId = getNextAvailableId("students", "id");
        if (newId == -1) {
            JOptionPane.showMessageDialog(this, "Ошибка получения свободного ID!", "Ошибка", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String email = studentEmailField.getText().trim();
        String phone = studentPhoneField.getText().trim();

        if (email.isEmpty()) {
            email = null;
        }
        if (phone.isEmpty()) {
            phone = null;
        }

        String query = "INSERT INTO students (id, full_name, group_id, email, phone) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, newId);
            pstmt.setString(2, name);
            pstmt.setInt(3, groupId);
            pstmt.setString(4, email);
            pstmt.setString(5, phone);
            pstmt.executeUpdate();

            studentNameField.setText("");
            studentEmailField.setText("");
            studentPhoneField.setText("");
            refreshAllTables();
            updateStatus("Студент добавлен (ID: " + newId + ")");
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Ошибка: " + e.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteStudents() {
        int[] selectedRows = studentTable.getSelectedRows();
        if (selectedRows.length == 0) {
            JOptionPane.showMessageDialog(this, "Выберите студентов для удаления!",
                    "Предупреждение", JOptionPane.WARNING_MESSAGE);
            return;
        }

        StringBuilder names = new StringBuilder();
        int[] ids = new int[selectedRows.length];
        for (int i = 0; i < selectedRows.length; i++) {
            int modelRow = studentTable.convertRowIndexToModel(selectedRows[i]);
            ids[i] = (int) studentModel.getValueAt(modelRow, 0);
            String name = (String) studentModel.getValueAt(modelRow, 1);
            if (i > 0) names.append(", ");
            names.append(name);
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Удалить выбранных студентов (" + selectedRows.length + " шт.)?\n" + names,
                "Подтверждение", JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            try (Connection conn = getConnection();
                 PreparedStatement pstmt = conn.prepareStatement("DELETE FROM students WHERE id = ?")) {
                for (int id : ids) {
                    pstmt.setInt(1, id);
                    pstmt.addBatch();
                }
                pstmt.executeBatch();
                refreshAllTables();
                updateStatus("Удалено студентов: " + selectedRows.length);
            } catch (SQLException e) {
                JOptionPane.showMessageDialog(this, "Ошибка: " + e.getMessage(),
                        "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void addGroup() {
        String name = groupNameField.getText().trim();
        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Введите название группы!", "Ошибка", JOptionPane.ERROR_MESSAGE);
            return;
        }

        int newId = getNextAvailableId("groups", "id");
        if (newId == -1) {
            JOptionPane.showMessageDialog(this, "Ошибка получения свободного ID!", "Ошибка", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String query = "INSERT INTO groups (id, name) VALUES (?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, newId);
            pstmt.setString(2, name);
            pstmt.executeUpdate();

            groupNameField.setText("");
            refreshAllTables();
            updateStatus("Группа добавлена (ID: " + newId + ")");
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Ошибка: " + e.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteGroups() {
        int[] selectedRows = groupTable.getSelectedRows();
        if (selectedRows.length == 0) {
            JOptionPane.showMessageDialog(this, "Выберите группы для удаления!",
                    "Предупреждение", JOptionPane.WARNING_MESSAGE);
            return;
        }

        StringBuilder names = new StringBuilder();
        int[] ids = new int[selectedRows.length];
        for (int i = 0; i < selectedRows.length; i++) {
            int modelRow = groupTable.convertRowIndexToModel(selectedRows[i]);
            ids[i] = (int) groupModel.getValueAt(modelRow, 0);
            String name = (String) groupModel.getValueAt(modelRow, 1);
            if (i > 0) names.append(", ");
            names.append(name);
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Удалить выбранные группы (" + selectedRows.length + " шт.)?\n" + names +
                        "\n\nВНИМАНИЕ! Студенты и занятия в этих группах будут удалены!",
                "Подтверждение", JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            try (Connection conn = getConnection();
                 PreparedStatement pstmt = conn.prepareStatement("DELETE FROM groups WHERE id = ?")) {
                for (int id : ids) {
                    pstmt.setInt(1, id);
                    pstmt.addBatch();
                }
                pstmt.executeBatch();
                refreshAllTables();
                updateStatus("Удалено групп: " + selectedRows.length);
            } catch (SQLException e) {
                JOptionPane.showMessageDialog(this, "Ошибка: " + e.getMessage(),
                        "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void addSubject() {
        String name = subjectNameField.getText().trim();
        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Введите название предмета!", "Ошибка", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String teacher = subjectTeacherField.getText().trim();
        if (teacher.isEmpty()) {
            teacher = null;
        }

        int newId = getNextAvailableId("subjects", "id");
        if (newId == -1) {
            JOptionPane.showMessageDialog(this, "Ошибка получения свободного ID!", "Ошибка", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String query = "INSERT INTO subjects (id, name, teacher) VALUES (?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, newId);
            pstmt.setString(2, name);
            pstmt.setString(3, teacher);
            pstmt.executeUpdate();

            subjectNameField.setText("");
            subjectTeacherField.setText("");
            refreshAllTables();
            updateStatus("Предмет добавлен (ID: " + newId + ")");
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Ошибка: " + e.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteSubjects() {
        int[] selectedRows = subjectTable.getSelectedRows();
        if (selectedRows.length == 0) {
            JOptionPane.showMessageDialog(this, "Выберите предметы для удаления!",
                    "Предупреждение", JOptionPane.WARNING_MESSAGE);
            return;
        }

        StringBuilder names = new StringBuilder();
        int[] ids = new int[selectedRows.length];
        for (int i = 0; i < selectedRows.length; i++) {
            int modelRow = subjectTable.convertRowIndexToModel(selectedRows[i]);
            ids[i] = (int) subjectModel.getValueAt(modelRow, 0);
            String name = (String) subjectModel.getValueAt(modelRow, 1);
            if (i > 0) names.append(", ");
            names.append(name);
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Удалить выбранные предметы (" + selectedRows.length + " шт.)?\n" + names,
                "Подтверждение", JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            try (Connection conn = getConnection();
                 PreparedStatement pstmt = conn.prepareStatement("DELETE FROM subjects WHERE id = ?")) {
                for (int id : ids) {
                    pstmt.setInt(1, id);
                    pstmt.addBatch();
                }
                pstmt.executeBatch();
                refreshAllTables();
                updateStatus("Удалено предметов: " + selectedRows.length);
            } catch (SQLException e) {
                JOptionPane.showMessageDialog(this, "Ошибка: " + e.getMessage(),
                        "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void addLesson(String groupName, String subjectName) {
        String dateStr = lessonDateField.getText().trim();
        if (groupName == null || subjectName == null || dateStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Заполните все поля!", "Ошибка", JOptionPane.ERROR_MESSAGE);
            return;
        }
        int groupId = getGroupIdByName(groupName);
        int subjectId = getSubjectIdByName(subjectName);
        if (groupId == -1 || subjectId == -1) return;

        try {
            Date date = Date.valueOf(dateStr);

            int newLessonId = getNextAvailableId("lessons", "id");
            if (newLessonId == -1) {
                JOptionPane.showMessageDialog(this, "Ошибка получения свободного ID!", "Ошибка", JOptionPane.ERROR_MESSAGE);
                return;
            }

            String query = "INSERT INTO lessons (id, group_id, subject_id, date, topic, type) VALUES (?, ?, ?, ?, ?, ?)";
            try (Connection conn = getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, newLessonId);
                pstmt.setInt(2, groupId);
                pstmt.setInt(3, subjectId);
                pstmt.setDate(4, date);
                pstmt.setString(5, lessonTopicField.getText().trim());
                pstmt.setString(6, (String) lessonTypeCombo.getSelectedItem());
                pstmt.executeUpdate();

                String attQuery = "INSERT INTO attendance (student_id, lesson_id, status) " +
                        "SELECT id, ?, true FROM students WHERE group_id = ?";
                try (PreparedStatement attStmt = conn.prepareStatement(attQuery)) {
                    attStmt.setInt(1, newLessonId);
                    attStmt.setInt(2, groupId);
                    attStmt.executeUpdate();
                }
            }

            lessonTopicField.setText("");
            refreshAllTables();
            updateStatus("Занятие добавлено (ID: " + newLessonId + ")");

        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this, "Неверный формат даты!", "Ошибка", JOptionPane.ERROR_MESSAGE);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Ошибка: " + e.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteLessons() {
        int[] selectedRows = lessonTable.getSelectedRows();
        if (selectedRows.length == 0) {
            JOptionPane.showMessageDialog(this, "Выберите занятия для удаления!",
                    "Предупреждение", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int[] ids = new int[selectedRows.length];
        for (int i = 0; i < selectedRows.length; i++) {
            int modelRow = lessonTable.convertRowIndexToModel(selectedRows[i]);
            ids[i] = (int) lessonModel.getValueAt(modelRow, 0);
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Удалить выбранные занятия (" + selectedRows.length + " шт.)?\n" +
                        "ВНИМАНИЕ! Записи посещаемости по этим занятиям будут удалены!",
                "Подтверждение", JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            try (Connection conn = getConnection();
                 PreparedStatement pstmt = conn.prepareStatement("DELETE FROM lessons WHERE id = ?")) {
                for (int id : ids) {
                    pstmt.setInt(1, id);
                    pstmt.addBatch();
                }
                pstmt.executeBatch();
                refreshAllTables();
                updateStatus("Удалено занятий: " + selectedRows.length);
            } catch (SQLException e) {
                JOptionPane.showMessageDialog(this, "Ошибка: " + e.getMessage(),
                        "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void loadAttendance() {
        attendanceModel.setRowCount(0);
        String selected = (String) lessonCombo.getSelectedItem();
        if (selected == null) return;
        String[] parts = selected.split(" - ");
        if (parts.length < 2) return;

        try {
            int lessonId = Integer.parseInt(parts[0]);
            currentLessonId = lessonId;
            String query = "SELECT a.*, s.full_name FROM attendance a " +
                    "JOIN students s ON a.student_id = s.id WHERE a.lesson_id = ? ORDER BY s.full_name";
            try (Connection conn = getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, lessonId);
                ResultSet rs = pstmt.executeQuery();
                while (rs.next()) {
                    attendanceModel.addRow(new Object[]{
                            rs.getInt("student_id"),
                            rs.getString("full_name"),
                            rs.getBoolean("status") ? "Присутствовал" : "Отсутствовал",
                            rs.getString("reason") != null ? rs.getString("reason") : ""
                    });
                }
                updateStatus("Загружена посещаемость");
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void saveAttendance() {
        if (currentLessonId == -1) {
            JOptionPane.showMessageDialog(this, "Выберите занятие!", "Предупреждение", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String query = "UPDATE attendance SET status = ?, reason = ? WHERE student_id = ? AND lesson_id = ?";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            for (int i = 0; i < attendanceModel.getRowCount(); i++) {
                int studentId = (int) attendanceModel.getValueAt(i, 0);
                String statusStr = (String) attendanceModel.getValueAt(i, 2);
                String reason = (String) attendanceModel.getValueAt(i, 3);
                pstmt.setBoolean(1, "Присутствовал".equals(statusStr));
                pstmt.setString(2, reason != null && !reason.isEmpty() ? reason : null);
                pstmt.setInt(3, studentId);
                pstmt.setInt(4, currentLessonId);
                pstmt.addBatch();
            }
            pstmt.executeBatch();
            JOptionPane.showMessageDialog(this, "Изменения сохранены!", "Успех", JOptionPane.INFORMATION_MESSAGE);
            loadAttendance();
            updateStatus("Посещаемость сохранена");
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Ошибка: " + e.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void refreshAllTables() {
        refreshStudents();
        refreshGroups();
        refreshSubjects();
        refreshLessons();

        loadGroupsToCombo(groupCombo);
        loadGroupsToCombo(groupComboLesson);
        loadSubjectsToCombo(subjectCombo);
        loadLessonsToCombo(lessonCombo);

        updateStatistics();
    }

    private void refreshStudents() {
        studentModel.setRowCount(0);
        String query = "SELECT s.id, s.full_name, g.name as group_name, s.email, s.phone " +
                "FROM students s LEFT JOIN groups g ON s.group_id = g.id ORDER BY s.full_name";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                studentModel.addRow(new Object[]{
                        rs.getInt("id"), rs.getString("full_name"), rs.getString("group_name"),
                        rs.getString("email"), rs.getString("phone")
                });
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private void refreshGroups() {
        groupModel.setRowCount(0);
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT id, name FROM groups ORDER BY name")) {
            while (rs.next()) {
                groupModel.addRow(new Object[]{rs.getInt("id"), rs.getString("name")});
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private void refreshSubjects() {
        subjectModel.setRowCount(0);
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT id, name, teacher FROM subjects ORDER BY name")) {
            while (rs.next()) {
                subjectModel.addRow(new Object[]{rs.getInt("id"), rs.getString("name"), rs.getString("teacher")});
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private void refreshLessons() {
        lessonModel.setRowCount(0);
        String query = "SELECT l.id, g.name as group_name, s.name as subject_name, " +
                "l.date, l.topic, l.type FROM lessons l " +
                "JOIN groups g ON l.group_id = g.id JOIN subjects s ON l.subject_id = s.id " +
                "ORDER BY l.date DESC";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                lessonModel.addRow(new Object[]{
                        rs.getInt("id"), rs.getString("group_name"), rs.getString("subject_name"),
                        rs.getDate("date"), rs.getString("topic"), rs.getString("type")
                });
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                FlatLightLaf.setup();
            } catch (Exception e) {
                e.printStackTrace();
            }
            new AttendanceJournal();
        });
    }
}