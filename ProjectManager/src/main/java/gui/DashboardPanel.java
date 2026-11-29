package gui;

import auth.VaultService;
import exceptions.SessionLockedException;
import models.Password;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Searchable list of the user's entries, with the Settings menu and Create Entry button.
 *  FR-2a: Create Entry - button to add new credentials
 *  FR-7: Credential Search & Filtering - real-time search across all entries
 */
public class DashboardPanel extends JPanel
{
    private static final long serialVersionUID = 1L;

    private final MainWindow window;
    private final JPanel entryList = new JPanel();
    private final JTextField searchField = new JTextField();
    private final JButton createEntryButton = new JButton("Create Entry");
    private List<Password> allEntries = new ArrayList<>();

    public DashboardPanel(MainWindow window)
    {
        this.window = window;
        buildLayout();

        // FR-2a: Create new entry
        createEntryButton.addActionListener(e -> window.showEntryForm(null));
        // FR-7: Real-time search filtering as user types
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { renderEntries(); }
            public void removeUpdate(DocumentEvent e) { renderEntries(); }
            public void changedUpdate(DocumentEvent e) { renderEntries(); }
        });

        // CardLayout fires componentShown each time this card is switched to
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e)
            {
                loadEntries();
            }
        });
    }

    private void buildLayout()
    {
        setLayout(new BorderLayout());

        // Everything in NORTH stays put; only the entry list scrolls
        JPanel top = new JPanel(new BorderLayout());
        top.add(buildMenuBar(), BorderLayout.NORTH);

        JPanel toolbar = new JPanel(new BorderLayout(10, 0));
        toolbar.setBorder(BorderFactory.createEmptyBorder(8, 20, 8, 20));
        toolbar.add(new JLabel("Search:"), BorderLayout.WEST);
        toolbar.add(searchField, BorderLayout.CENTER);
        toolbar.add(createEntryButton, BorderLayout.EAST);
        top.add(toolbar, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        entryList.setLayout(new BoxLayout(entryList, BoxLayout.Y_AXIS));
        entryList.setBorder(BorderFactory.createEmptyBorder(5, 20, 5, 20));

        // Wrapping in NORTH keeps a short list at the top instead of stretched over the whole area
        JPanel listHolder = new JPanel(new BorderLayout());
        listHolder.add(entryList, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(listHolder);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
    }

    private JMenuBar buildMenuBar()
    {
        JMenuItem logout = new JMenuItem("Log out");
        logout.addActionListener(e -> window.logout());

        JMenuItem help = new JMenuItem("Help");
        help.addActionListener(e -> JOptionPane.showMessageDialog(this,
            "Click an entry to see its details, copy, edit, or delete it.\n"
            + "Copied credentials are cleared from the clipboard after 30 seconds.\n"
            + "Your session locks after 10 minutes without activity.",
            "Help", JOptionPane.INFORMATION_MESSAGE));

        JMenu settings = new JMenu("Settings");
        settings.add(logout);
        settings.add(help);

        JMenuBar bar = new JMenuBar();
        bar.add(settings);
        return bar;
    }

    private void loadEntries()
    {
        searchField.setText("");

        try
        {
            allEntries = VaultService.listEntries(window.getSession());
            renderEntries();
        }
        catch (SessionLockedException ex)
        {
            window.logout();
        }
        catch (SQLException ex)
        {
            entryList.removeAll();
            entryList.add(new JLabel("Could not load entries. Please try again."));
            entryList.revalidate();
            entryList.repaint();
        }
    }

    private void renderEntries()
    {
        entryList.removeAll();
        String query = searchField.getText().trim().toLowerCase(Locale.ROOT);

        for (Password entry : allEntries)
        {
            if (matches(entry, query))
            {
                entryList.add(buildEntryButton(entry));
                entryList.add(Box.createVerticalStrut(10));
            }
        }

        if (entryList.getComponentCount() == 0)
        {
            entryList.add(new JLabel(allEntries.isEmpty() ? "No entries yet." : "No matching entries."));
        }

        entryList.revalidate();
        entryList.repaint();
    }

    private static boolean matches(Password entry, String query)
    {
        return query.isEmpty()
            || contains(entry.getTitle(), query)
            || contains(entry.getUsername(), query)
            || contains(entry.getUrl(), query);
    }

    private static boolean contains(String field, String query)
    {
        return field != null && field.toLowerCase(Locale.ROOT).contains(query);
    }

    private JButton buildEntryButton(Password entry)
    {
        JButton button = new JButton(entry.getTitle());
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setFont(button.getFont().deriveFont(16f));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        button.setPreferredSize(new Dimension(0, 50));
        button.addActionListener(e -> window.showEntry(entry));
        return button;
    }
}
