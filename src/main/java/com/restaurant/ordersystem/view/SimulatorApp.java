/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.view;

import com.restaurant.ordersystem.client.ServerConnection;
import java.awt.*;
import java.io.*;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import javax.swing.*;

/*
 * Demo tool (not part of the restaurant).
 * Every fake customer / staff member opens its OWN connection to the server,
 * so the server really gets separate threads hitting it at the same moment.
 * A CountDownLatch holds them all until everyone is connected, then releases them together.
 */
public class SimulatorApp extends JFrame {
    private static final String HOST = ServerConnection.HOST;
    private static final int PORT = ServerConnection.PORT;

    // Menu and table data loaded from the server
    private final List<String[]> menu = new ArrayList<>();          // id,name,price,category,needsPrep,available
    private final List<Integer> tables = new ArrayList<>();
    private final Map<Integer, Integer> courseTable = Collections.synchronizedMap(new HashMap<>());
    private final Set<Integer> claimed = Collections.synchronizedSet(new HashSet<>()); // course numbers already reported

    private final JSpinner spnCount = new JSpinner(new SpinnerNumberModel(3, 1, 10, 1));
    private final JCheckBox chkRandom = new JCheckBox("Random orders", true);
    private final JComboBox<Integer> cmbTable = new JComboBox<>();
    private final JComboBox<String> cmbItem = new JComboBox<>();
    private final JSpinner spnQty = new JSpinner(new SpinnerNumberModel(1, 1, 10, 1));
    private final JButton btnFire = new JButton("Fire Orders At Once");

    // Planned orders (used when Random is off): each entry = {table, itemId, qty}
    private final List<int[]> plan = new ArrayList<>();
    private final DefaultListModel<String> planModel = new DefaultListModel<>();
    private final JList<String> planList = new JList<>(planModel);
    private final JButton btnAddPlan = new JButton("Add to Plan");
    private final JButton btnRemovePlan = new JButton("Remove");
    private final JButton btnClearPlan = new JButton("Clear");

    private final JTextField txtCourseId = new JTextField(5);
    private final JComboBox<String> cmbRace = new JComboBox<>(new String[]{
            "Two waiters pick up the same food",
            "Customer cancels while kitchen starts"});
    private final JButton btnRace = new JButton("Run Race");

    private final JTextArea txtLog = new JTextArea();
    private final Random random = new Random();

    public SimulatorApp() {
        super("Simulator (Demo Tool)");

        JPanel orders = new JPanel(new FlowLayout(FlowLayout.LEFT));
        orders.setBorder(BorderFactory.createTitledBorder("Concurrent Orders"));
        orders.add(new JLabel("How many:"));
        orders.add(spnCount);
        orders.add(chkRandom);
        orders.add(new JLabel("Table:"));
        orders.add(cmbTable);
        orders.add(new JLabel("Item:"));
        orders.add(cmbItem);
        orders.add(new JLabel("Qty:"));
        orders.add(spnQty);
        orders.add(btnAddPlan);
        orders.add(btnFire);

        JPanel race = new JPanel(new FlowLayout(FlowLayout.LEFT));
        race.setBorder(BorderFactory.createTitledBorder("Race Condition Test"));
        race.add(new JLabel("Course #:"));
        race.add(txtCourseId);
        race.add(cmbRace);
        race.add(btnRace);

        JButton btnStaff = new JButton("Open Staff Login");
        JButton btnCustomer = new JButton("Open Customer Tablet");
        JPanel screens = new JPanel(new FlowLayout(FlowLayout.LEFT));
        screens.setBorder(BorderFactory.createTitledBorder("Open Screens"));
        screens.add(btnStaff);
        screens.add(btnCustomer);
        btnStaff.addActionListener(e -> launch("com.restaurant.ordersystem.view.StaffApp"));
        btnCustomer.addActionListener(e -> launch("com.restaurant.ordersystem.view.CustomerApp"));

        JPanel top = new JPanel(new GridLayout(3, 1));
        top.add(screens);
        top.add(orders);
        top.add(race);

        txtLog.setEditable(false);
        txtLog.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));

        JPanel planButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        planButtons.add(btnRemovePlan);
        planButtons.add(btnClearPlan);
        JPanel planPanel = new JPanel(new BorderLayout());
        planPanel.setBorder(BorderFactory.createTitledBorder("Planned Orders (Random off)"));
        planPanel.add(new JScrollPane(planList), BorderLayout.CENTER);
        planPanel.add(planButtons, BorderLayout.SOUTH);
        planPanel.setPreferredSize(new Dimension(300, 0));

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(txtLog), BorderLayout.CENTER);
        add(planPanel, BorderLayout.EAST);

        chkRandom.addActionListener(e -> updateFixedFields());
        updateFixedFields();
        btnFire.addActionListener(e -> new Thread(this::fireOrders).start());
        btnAddPlan.addActionListener(e -> addToPlan());
        btnRemovePlan.addActionListener(e -> {
            int i = planList.getSelectedIndex();
            if (i >= 0) { plan.remove(i); planModel.remove(i); }
        });
        btnClearPlan.addActionListener(e -> { plan.clear(); planModel.clear(); });
        btnRace.addActionListener(e -> new Thread(this::runRace).start());

        setSize(1300, 600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
    }

    // Opens a screen as its own program, so it gets its own connection (and its own server thread)
    private void launch(String mainClass) {
        try {
            String javaExe = java.nio.file.Paths.get(System.getProperty("java.home"), "bin", "java").toString();
            new ProcessBuilder(javaExe, "-cp", System.getProperty("java.class.path"), mainClass)
                    .inheritIO().start();
            log("Opened " + mainClass.substring(mainClass.lastIndexOf('.') + 1));
        } catch (IOException e) {
            log("Couldn't open screen: " + e.getMessage());
        }
    }

    private void updateFixedFields() {
        boolean fixed = !chkRandom.isSelected();
        cmbTable.setEnabled(fixed);
        cmbItem.setEnabled(fixed);
        spnQty.setEnabled(fixed);
        btnAddPlan.setEnabled(fixed);
        spnCount.setEnabled(!fixed);
    }

    private void log(String text) {
        SwingUtilities.invokeLater(() -> {
            txtLog.append(text + "\n");
            txtLog.setCaretPosition(txtLog.getDocument().getLength());
        });
    }

    // A background connection that loads menu/tables and remembers which table each course belongs to
    private void startWatcher() throws IOException {
        Socket s = new Socket(HOST, PORT);
        PrintWriter out = new PrintWriter(s.getOutputStream(), true);
        BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
        Thread t = new Thread(() -> {
            try {
                String line;
                while ((line = in.readLine()) != null) {
                    String[] p = line.split("\\|", -1);
                    switch (p[0]) {
                        case "MENU":
                            synchronized (menu) {
                                menu.clear();
                                for (String entry : p[1].split(";")) {
                                    if (entry.isBlank()) continue;
                                    String[] m = entry.split(",");
                                    m[1] = URLDecoder.decode(m[1], StandardCharsets.UTF_8);   // name is URL-encoded
                                    menu.add(m);
                                }
                            }
                            SwingUtilities.invokeLater(this::fillItems);
                            break;
                        case "MENU_UPDATE":
                            out.println("GET_MENU");
                            break;
                        case "TABLES":
                            synchronized (tables) {
                                tables.clear();
                                for (String n : p[1].split(",")) if (!n.isBlank()) tables.add(Integer.parseInt(n));
                            }
                            SwingUtilities.invokeLater(this::fillTables);
                            break;
                        case "COURSE_NEW":
                        case "COURSE_UPDATE":
                            courseTable.put(Integer.parseInt(p[1]), Integer.parseInt(p[2]));
                            break;
                    }
                }
            } catch (IOException e) {
                log("Lost connection to server");
            }
        });
        t.setDaemon(true);
        t.start();
        out.println("GET_MENU");
        out.println("GET_TABLES");
        out.println("GET_ACTIVE");
    }

    private void fillItems() {
        cmbItem.removeAllItems();
        synchronized (menu) {
            for (String[] m : menu) {
                if (Boolean.parseBoolean(m[5])) cmbItem.addItem(m[0] + " - " + m[1]);
            }
        }
    }

    private void fillTables() {
        cmbTable.removeAllItems();
        synchronized (tables) {
            for (int t : tables) cmbTable.addItem(t);
        }
    }

    private String[] findItem(int id) {
        synchronized (menu) {
            for (String[] m : menu) if (Integer.parseInt(m[0]) == id) return m;
        }
        return null;
    }

    // ---------- Concurrent orders ----------

    private void addToPlan() {
        Integer table = (Integer) cmbTable.getSelectedItem();
        String sel = (String) cmbItem.getSelectedItem();
        if (table == null || sel == null) { log("Pick a table and an item first"); return; }
        int itemId = Integer.parseInt(sel.split(" - ")[0]);
        int qty = (Integer) spnQty.getValue();
        plan.add(new int[]{table, itemId, qty});
        planModel.addElement("Table " + table + ": " + sel.split(" - ", 2)[1] + " x" + qty);
    }

    private void fireOrders() {
        boolean randomMode = chkRandom.isSelected();

        List<String[]> available = new ArrayList<>();
        List<Integer> tableList;
        synchronized (menu) { for (String[] m : menu) if (Boolean.parseBoolean(m[5])) available.add(m); }
        synchronized (tables) { tableList = new ArrayList<>(tables); }
        if (tableList.isEmpty()) { log("No tables loaded yet"); return; }
        if (available.isEmpty()) { log("Nothing to order: every menu item is switched off"); return; }

        // Build the list of orders to fire: random ones, or the planned list
        List<int[]> toFire = new ArrayList<>();   // {table, itemId, qty}
        if (randomMode) {
            int count = (Integer) spnCount.getValue();
            for (int i = 0; i < count; i++) {
                String[] m = available.get(random.nextInt(available.size()));
                toFire.add(new int[]{tableList.get(random.nextInt(tableList.size())),
                                     Integer.parseInt(m[0]), 1 + random.nextInt(3)});
            }
        } else {
            if (plan.isEmpty()) { log("Plan is empty: pick a table + item and press Add to Plan"); return; }
            toFire.addAll(plan);
        }

        int count = toFire.size();
        CountDownLatch ready = new CountDownLatch(count);
        CountDownLatch go = new CountDownLatch(1);
        log("---- Firing " + count + " orders ----");

        for (int i = 1; i <= count; i++) {
            final int sim = i;
            final int table = toFire.get(i - 1)[0];
            final String[] item = findItem(toFire.get(i - 1)[1]);
            final int qty = toFire.get(i - 1)[2];
            if (item == null) { log("Customer " + sim + ": item no longer exists"); ready.countDown(); continue; }

            new Thread(() -> {
                try (Socket s = new Socket(HOST, PORT);
                     PrintWriter out = new PrintWriter(s.getOutputStream(), true);
                     BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()))) {

                    out.println("TABLE|" + table);           // act as that table's tablet
                    String line;
                    while ((line = in.readLine()) != null && !line.startsWith("TABLE_OK")) { }

                    ready.countDown();
                    go.await();                               // everyone waits here...

                    out.println("PLACE|" + table + "|" + item[3] + "|" + item[0] + ":" + qty);
                    log("Customer " + sim + " (Table " + table + ") ordered " + item[1] + " x" + qty);

                    s.setSoTimeout(3000);
                    while ((line = in.readLine()) != null) {
                        String[] p = line.split("\\|", -1);
                        if (p[0].equals("ERROR")) {
                            log("Customer " + sim + ": REJECTED - " + p[1]);
                            break;
                        }
                        if (p[0].equals("COURSE_NEW") && Integer.parseInt(p[2]) == table
                                && p[6].contains(item[1] + " x" + qty)
                                && claimed.add(Integer.parseInt(p[1]))) {
                            log("Customer " + sim + ": server saved it as course #" + p[1]);
                            break;
                        }
                    }
                } catch (SocketTimeoutException e) {
                    log("Customer " + sim + ": no reply in time");
                } catch (Exception e) {
                    log("Customer " + sim + ": error - " + e.getMessage());
                }
            }).start();
        }

        try {
            ready.await();
            log("All " + count + " connected. GO!");
            go.countDown();                                   // ...then all fire at the same moment
        } catch (InterruptedException ignored) { }
    }

    // ---------- Race condition test ----------

    private void runRace() {
        int courseId;
        try {
            courseId = Integer.parseInt(txtCourseId.getText().trim());
        } catch (NumberFormatException e) {
            log("Enter a course number first");
            return;
        }

        boolean waiters = cmbRace.getSelectedIndex() == 0;
        String nameA, nameB, setupA, setupB, actionA, actionB;
        if (waiters) {
            // Course must be READY. Both waiters try to pick it up.
            nameA = "waiter1"; setupA = "LOGIN|waiter1|waiter123"; actionA = "STATUS|" + courseId + "|SERVING";
            nameB = "waiter2"; setupB = "LOGIN|waiter2|waiter123"; actionB = "STATUS|" + courseId + "|SERVING";
        } else {
            // Course must be PLACED. Customer cancels while kitchen starts it.
            Integer table = courseTable.get(courseId);
            if (table == null) { log("Unknown course #" + courseId + " (place it while the simulator is open)"); return; }
            nameA = "Customer (Table " + table + ")"; setupA = "TABLE|" + table;
            actionA = "STATUS|" + courseId + "|CANCELLED";
            nameB = "kitchen1"; setupB = "LOGIN|kitchen1|kitchen123"; actionB = "STATUS|" + courseId + "|PREPARING";
        }

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        log("---- Race on course #" + courseId + ": " + cmbRace.getSelectedItem() + " ----");
        new Thread(() -> racer(nameA, setupA, actionA, ready, go)).start();
        new Thread(() -> racer(nameB, setupB, actionB, ready, go)).start();
        try {
            ready.await();
            log("Both ready. GO!");
            go.countDown();
        } catch (InterruptedException ignored) { }
    }

    private void racer(String name, String setup, String action, CountDownLatch ready, CountDownLatch go) {
        try (Socket s = new Socket(HOST, PORT);
             PrintWriter out = new PrintWriter(s.getOutputStream(), true);
             BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()))) {

            out.println(setup);
            String line;
            while ((line = in.readLine()) != null) {
                if (line.startsWith("LOGIN_FAIL")) { log(name + ": login failed (does this account exist?)"); ready.countDown(); return; }
                if (line.startsWith("LOGIN_OK") || line.startsWith("TABLE_OK")) break;
            }

            ready.countDown();
            go.await();
            out.println(action);

            // Read replies briefly: an ERROR means this one lost
            s.setSoTimeout(1500);
            boolean rejected = false;
            String reason = "";
            try {
                while ((line = in.readLine()) != null) {
                    if (line.startsWith("ERROR|")) { rejected = true; reason = line.substring(6); break; }
                }
            } catch (SocketTimeoutException ignored) { }
            log(name + (rejected ? ": REJECTED - " + reason : ": WON"));
        } catch (Exception e) {
            log(name + ": error - " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            SimulatorApp app = new SimulatorApp();
            try {
                app.startWatcher();
                app.setVisible(true);
            } catch (IOException e) {
                JOptionPane.showMessageDialog(null, "Can't reach the server. Is it running?");
                System.exit(0);
            }
        });
    }
}