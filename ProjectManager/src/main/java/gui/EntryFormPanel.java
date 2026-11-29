package gui;

import auth.VaultService;
import exceptions.SessionLockedException;
import models.Password;
import services.PasswordGenerator;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.sql.SQLException;
import java.util.Arrays;

/** Create form when editing is null, edit form otherwise.
 *  FR-2a: Create Entry - form for adding new credentials
 *  FR-2c: Edit Entry - form for updating existing credentials
 *  FR-3: Password Generator - generates strong passwords
 *  FR-6: Secure Password Visibility Toggle - show/hide while typing
 */
public class EntryFormPanel extends JPanel
{
    private static final long serialVersionUID = 1L;
    private static final int GENERATED_LENGTH = 16;

    private final MainWindow window;
    private final PasswordGenerator generator = new PasswordGenerator();
    private final JLabel titleLabel = new JLabel("", SwingConstants.CENTER);
    private final JTextField nameField = new JTextField(25);
    private final JTextField usernameField = new JTextField(25);
    private final JLabel passwordLabel = new JLabel();
    private final JPasswordField passwordField = new JPasswordField(25);
    private final JButton revealButton = new JButton("Show");
    private final JButton generateButton = new JButton("Generate");
    private final JTextField urlField = new JTextField(25);
    private final JTextField remarksField = new JTextField(25);
    private final JLabel errorLabel = new JLabel(" ");
    private final JButton saveButton = new JButton("Save");
    private final JButton cancelButton = new JButton("Cancel");
    private final char defaultEchoChar = passwordField.getEchoChar();

    private Password editing;

    public EntryFormPanel(MainWindow window)
    {
        this.window = window;
        buildLayout();

        // FR-6: Toggle password visibility while editing
        revealButton.addActionListener(e -> setPasswordVisible(passwordField.getEchoChar() != 0));
        // FR-3: Generate strong 16-character password with all character types
        generateButton.addActionListener(e -> {
            passwordField.setText(generator.generatePassword(GENERATED_LENGTH, true, true, true, true));
            setPasswordVisible(true);
        });
        saveButton.addActionListener(e -> attemptSave());
        cancelButton.addActionListener(e -> window.showPanel("dashboard"));

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentHidden(ComponentEvent e)
            {
                passwordField.setText("");
                setPasswordVisible(false);
            }
        });
    }

    private void buildLayout()
    {
        setLayout(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;

        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 24f));
        c.gridy = 0; c.insets = new Insets(0, 0, 15, 0);
        add(titleLabel, c);

        JPanel passwordButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        passwordButtons.add(revealButton);
        passwordButtons.add(generateButton);
        JPanel passwordRow = new JPanel(new BorderLayout());
        passwordRow.add(passwordField, BorderLayout.CENTER);
        passwordRow.add(passwordButtons, BorderLayout.EAST);

        int row = 1;
        row = addField(c, row, new JLabel("Name"), nameField);
        row = addField(c, row, new JLabel("Username"), usernameField);
        row = addField(c, row, passwordLabel, passwordRow);
        row = addField(c, row, new JLabel("URL (optional)"), urlField);
        row = addField(c, row, new JLabel("Remarks (optional)"), remarksField);

        errorLabel.setForeground(Color.RED);
        errorLabel.setHorizontalAlignment(SwingConstants.CENTER);
        c.gridy = row++; c.insets = new Insets(5, 0, 5, 0);
        add(errorLabel, c);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        buttons.add(saveButton);
        buttons.add(cancelButton);
        c.gridy = row;
        add(buttons, c);
    }

    private int addField(GridBagConstraints c, int row, JLabel label, JComponent field)
    {
        c.gridy = row++; c.insets = new Insets(0, 0, 2, 0);
        add(label, c);
        c.gridy = row++; c.insets = new Insets(0, 0, 10, 0);
        add(field, c);
        return row;
    }

    public void load(Password entry)
    {
        editing = entry;
        boolean isNew = entry == null;

        titleLabel.setText(isNew ? "New Entry" : "Edit Entry");
        passwordLabel.setText(isNew ? "Password" : "Password (leave blank to keep current)");
        nameField.setText(isNew ? "" : entry.getTitle());
        usernameField.setText(isNew ? "" : entry.getUsername());
        urlField.setText(isNew || entry.getUrl() == null ? "" : entry.getUrl());
        remarksField.setText(isNew || entry.getRemarks() == null ? "" : entry.getRemarks());
        passwordField.setText("");
        setPasswordVisible(false);
        errorLabel.setText(" ");
    }

    private void setPasswordVisible(boolean visible)
    {
        passwordField.setEchoChar(visible ? (char) 0 : defaultEchoChar);
        revealButton.setText(visible ? "Hide" : "Show");
    }

    private void attemptSave()
    {
        String name = nameField.getText().trim();
        String username = usernameField.getText().trim();
        String url = urlField.getText().trim();
        String remarks = remarksField.getText().trim();
        char[] password = passwordField.getPassword();

        try
        {
            if (name.isEmpty() || username.isEmpty() || (editing == null && password.length == 0))
            {
                errorLabel.setText("Name, username, and password are required.");
                return;
            }

            if (editing == null)
            {
                VaultService.addEntry(window.getSession(), name, username, password,
                    url.isEmpty() ? null : url, remarks.isEmpty() ? null : remarks);
            }
            else
            {
                VaultService.updateEntry(window.getSession(), editing.getPasswordID(), name, username,
                    password.length == 0 ? null : password,
                    url.isEmpty() ? null : url, remarks.isEmpty() ? null : remarks);
            }

            window.showPanel("dashboard");
        }
        catch (SessionLockedException ex)
        {
            window.logout();
        }
        catch (IllegalArgumentException ex)
        {
            errorLabel.setText(ex.getMessage());
        }
        catch (SQLException ex)
        {
            errorLabel.setText("Could not save entry. Please try again.");
        }
        finally
        {
            Arrays.fill(password, '\0');
        }
    }
}
