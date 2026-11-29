package gui;

import auth.VaultService;
import exceptions.DecryptionException;
import exceptions.SessionLockedException;
import models.Password;

import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.sql.SQLException;
import java.util.Arrays;

/** One entry's details: reveal, copy, open link, edit and delete.
 *  FR-2b: View Entry - displays credential details
 *  FR-4: Encrypted Clipboard Buffer - copies fields with auto-clear
 *  FR-6: Secure Password Visibility Toggle - show/hide password
 */
public class EntryPanel extends JPanel
{
    private static final long serialVersionUID = 1L;
    private static final String MASK = "••••••••";
    private static final int CLIPBOARD_CLEAR_SECONDS = 30;

    private final MainWindow window;
    private final JLabel titleLabel = new JLabel();
    private final JTextField usernameField = readOnlyField();
    private final JTextField passwordField = readOnlyField();
    private final JTextField urlField = readOnlyField();
    private final JTextField remarksField = readOnlyField();
    private final JButton revealButton = new JButton("Show Password");
    private final JButton copyUsernameButton = iconButton(new CopyIcon(), "Copy username");
    private final JButton copyPasswordButton = iconButton(new CopyIcon(), "Copy password");
    private final JButton openUrlButton = iconButton(new OpenLinkIcon(), "Open in browser");
    private final JButton editButton = new JButton("Edit");
    private final JButton deleteButton = new JButton("Delete");
    private final JButton backButton = new JButton("Back");
    private final JLabel statusLabel = new JLabel(" ");
    private final Timer clipboardTimer = new Timer(CLIPBOARD_CLEAR_SECONDS * 1000, e -> clearClipboard());

    private Password entry;
    private boolean revealed;
    private String copiedText;

    public EntryPanel(MainWindow window)
    {
        this.window = window;
        clipboardTimer.setRepeats(false);
        buildLayout();

        revealButton.addActionListener(e -> toggleReveal());
        copyUsernameButton.addActionListener(e -> copyToClipboard(entry.getUsername(), "username"));
        copyPasswordButton.addActionListener(e -> copyPassword());
        openUrlButton.addActionListener(e -> openUrl());
        editButton.addActionListener(e -> window.showEntryForm(entry));
        deleteButton.addActionListener(e -> attemptDelete());
        backButton.addActionListener(e -> window.showPanel("dashboard"));

        // Never leave a plaintext password on a screen nobody is looking at
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentHidden(ComponentEvent e)
            {
                hidePassword();
            }
        });
    }

    private void buildLayout()
    {
        setLayout(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);

        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 24f));
        c.gridx = 0; c.gridy = 0; c.gridwidth = 2;
        c.anchor = GridBagConstraints.CENTER;
        add(titleLabel, c);

        c.gridwidth = 1; c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        addRow(c, 1, "Username:", withButton(usernameField, copyUsernameButton));
        addRow(c, 2, "Password:", withButton(passwordField, copyPasswordButton));
        addRow(c, 3, "URL:", withButton(urlField, openUrlButton));
        addRow(c, 4, "Remarks:", remarksField);

        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.PLAIN, 11f));
        c.fill = GridBagConstraints.NONE;
        c.gridx = 0; c.gridwidth = 2; c.anchor = GridBagConstraints.CENTER;
        c.gridy = 5; add(statusLabel, c);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        actions.add(revealButton);
        actions.add(editButton);
        actions.add(deleteButton);
        actions.add(backButton);
        c.gridy = 6; add(actions, c);
    }

    private void addRow(GridBagConstraints c, int row, String label, JComponent field)
    {
        c.gridy = row;
        c.gridx = 0; add(new JLabel(label), c);
        c.gridx = 1; add(field, c);
    }

    private static JTextField readOnlyField()
    {
        JTextField field = new JTextField(20);
        field.setEditable(false);
        return field;
    }

    private static JPanel withButton(JTextField field, JButton button)
    {
        JPanel row = new JPanel(new BorderLayout(4, 0));
        row.add(field, BorderLayout.CENTER);
        row.add(button, BorderLayout.EAST);
        return row;
    }

    private static JButton iconButton(Icon icon, String tooltip)
    {
        JButton button = new JButton(icon);
        button.setToolTipText(tooltip);
        button.setMargin(new Insets(2, 4, 2, 4));
        button.setFocusable(false);
        return button;
    }

    public void showEntry(Password entry)
    {
        this.entry = entry;
        titleLabel.setText(entry.getTitle());
        usernameField.setText(entry.getUsername());
        urlField.setText(entry.getUrl() == null ? "" : entry.getUrl());
        openUrlButton.setVisible(entry.getUrl() != null);
        remarksField.setText(entry.getRemarks() == null ? "" : entry.getRemarks());
        hidePassword();
    }

    /** @return the plaintext (caller wipes it), or null after showing why it failed */
    private char[] decryptPassword()
    {
        try
        {
            return VaultService.revealPassword(window.getSession(), entry.getPasswordID());
        }
        catch (SessionLockedException ex)
        {
            window.logout();
        }
        catch (DecryptionException ex)
        {
            showError("This entry is damaged and cannot be decrypted.");
        }
        catch (SQLException ex)
        {
            showError("Database error. Please try again.");
        }

        return null;
    }

    // FR-6: Secure Password Visibility Toggle - show/hide password on demand
    private void toggleReveal()
    {
        if (revealed)
        {
            hidePassword();
            return;
        }

        char[] password = decryptPassword();

        if (password == null)
        {
            return;
        }

        passwordField.setText(new String(password));
        Arrays.fill(password, '\0');
        revealButton.setText("Hide Password");
        revealed = true;
    }

    private void copyPassword()
    {
        char[] password = decryptPassword();

        if (password == null)
        {
            return;
        }

        copyToClipboard(new String(password), "password");
        Arrays.fill(password, '\0');
    }

    // FR-4: Encrypted Clipboard Buffer - copy credentials to system clipboard
    private void copyToClipboard(String text, String what)
    {
        copiedText = text;
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
        clipboardTimer.restart();
        statusLabel.setForeground(UIManager.getColor("Label.foreground"));
        statusLabel.setText("Copied " + what + " (clears in " + CLIPBOARD_CLEAR_SECONDS + "s)");
    }

    // FR-4: Auto-clear clipboard after timeout to prevent credential theft
    private void clearClipboard()
    {
        Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();

        try
        {
            // Leave the clipboard alone if the user has since copied something else
            if (copiedText != null && copiedText.equals(clipboard.getData(DataFlavor.stringFlavor)))
            {
                clipboard.setContents(new StringSelection(""), null);
            }
        }
        catch (Exception ignored)
        {
            // Clipboard busy or holding non-text data: nothing of ours to clear
        }

        copiedText = null;
        statusLabel.setText(" ");
    }

    private void openUrl()
    {
        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE))
        {
            showError("Opening links is not supported on this system.");
            return;
        }

        try
        {
            // FieldRules already guarantees an http(s) URL with a host
            Desktop.getDesktop().browse(new URI(entry.getUrl()));
        }
        catch (IOException | URISyntaxException ex)
        {
            showError("Could not open the link.");
        }
    }

    private void attemptDelete()
    {
        int choice = JOptionPane.showConfirmDialog(this,
            "Delete \"" + entry.getTitle() + "\"? This cannot be undone.",
            "Delete Entry", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (choice != JOptionPane.YES_OPTION)
        {
            return;
        }

        try
        {
            VaultService.deleteEntry(window.getSession(), entry.getPasswordID());
            window.showPanel("dashboard");
        }
        catch (SessionLockedException ex)
        {
            window.logout();
        }
        catch (SQLException ex)
        {
            showError("Could not delete entry. Please try again.");
        }
    }

    private void showError(String message)
    {
        statusLabel.setForeground(Color.RED);
        statusLabel.setText(message);
    }

    private void hidePassword()
    {
        passwordField.setText(MASK);
        revealButton.setText("Show Password");
        revealed = false;

        if (!clipboardTimer.isRunning())
        {
            statusLabel.setText(" ");
        }
    }

    /** Two overlapping sheets, drawn so no image file is needed and it follows the theme's text color. */
    private static class CopyIcon implements Icon
    {
        public int getIconWidth()
        {
            return 14;
        }

        public int getIconHeight()
        {
            return 14;
        }

        public void paintIcon(Component c, Graphics g, int x, int y)
        {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(c.getForeground());
            g2.drawRoundRect(x, y, 8, 9, 2, 2);
            g2.setColor(c.getBackground());
            g2.fillRoundRect(x + 4, y + 4, 9, 9, 2, 2);
            g2.setColor(c.getForeground());
            g2.drawRoundRect(x + 4, y + 4, 9, 9, 2, 2);
            g2.dispose();
        }
    }

    /** A box with an arrow leaving its top-right corner: the usual "open externally" symbol. */
    private static class OpenLinkIcon implements Icon
    {
        public int getIconWidth()
        {
            return 14;
        }

        public int getIconHeight()
        {
            return 14;
        }

        public void paintIcon(Component c, Graphics g, int x, int y)
        {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(c.getForeground());
            g2.drawPolyline(new int[] {x + 6, x + 1, x + 1, x + 11, x + 11},
                            new int[] {y + 3, y + 3, y + 13, y + 13, y + 8}, 5);
            g2.drawLine(x + 6, y + 8, x + 13, y + 1);
            g2.drawPolyline(new int[] {x + 8, x + 13, x + 13}, new int[] {y + 1, y + 1, y + 6}, 3);
            g2.dispose();
        }
    }
}
