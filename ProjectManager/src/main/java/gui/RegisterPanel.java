package gui;

import auth.AccountService;
import models.User;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import java.util.Arrays;

/** New account form. Returns to login once the account is created.
 *  FR-1: User Authentication & Vault Access (registration portion)
 */
public class RegisterPanel extends JPanel
{
    private static final long serialVersionUID = 1L;

    private final MainWindow window;
    private final JTextField emailField = new JTextField(20);
    private final JTextField firstNameField = new JTextField(20);
    private final JTextField lastNameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JPasswordField confirmField = new JPasswordField(20);
    private final JLabel errorLabel = new JLabel(" ");
    private final JButton registerButton = new JButton("Register");
    private final JButton backButton = new JButton("Back to login");

    public RegisterPanel(MainWindow window)
    {
        this.window = window;
        buildLayout();

        registerButton.addActionListener(e -> attemptRegister());
        confirmField.addActionListener(e -> attemptRegister());
        backButton.addActionListener(e -> {
            clearFields();
            window.showPanel("login");
        });
    }

    private void buildLayout()
    {
        setLayout(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);

        JLabel title = new JLabel("Create Account");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 24f));
        c.gridx = 0; c.gridy = 0; c.gridwidth = 2;
        add(title, c);

        c.gridwidth = 1; c.anchor = GridBagConstraints.WEST;
        addRow(c, 1, "Email:", emailField);
        addRow(c, 2, "First name:", firstNameField);
        addRow(c, 3, "Last name:", lastNameField);
        addRow(c, 4, "Password:", passwordField);
        addRow(c, 5, "Confirm password:", confirmField);

        errorLabel.setForeground(Color.RED);
        c.gridx = 0; c.gridwidth = 2; c.anchor = GridBagConstraints.CENTER;
        c.gridy = 6; add(errorLabel, c);
        c.gridy = 7; add(registerButton, c);
        c.gridy = 8; add(backButton, c);
    }

    private void addRow(GridBagConstraints c, int row, String label, JComponent field)
    {
        c.gridy = row;
        c.gridx = 0; add(new JLabel(label), c);
        c.gridx = 1; add(field, c);
    }

    // FR-1: Creates new user account with email and master password
    private void attemptRegister()
    {
        char[] password = passwordField.getPassword();
        char[] confirm = confirmField.getPassword();

        try
        {
            if (!Arrays.equals(password, confirm))
            {
                errorLabel.setText("Passwords do not match.");
                return;
            }

            if (password.length < AccountService.MIN_MASTER_PASSWORD_LENGTH)
            {
                errorLabel.setText("Password must be at least "
                    + AccountService.MIN_MASTER_PASSWORD_LENGTH + " characters.");
                return;
            }

            // The User constructor validates and normalizes the fields
            User user = new User(emailField.getText(), firstNameField.getText(), lastNameField.getText(), null);

            AccountService.register(user, password);

            clearFields();
            JOptionPane.showMessageDialog(this, "Account created. Please log in.");
            window.showPanel("login");
        }
        catch (IllegalArgumentException ex)
        {
            errorLabel.setText(ex.getMessage());
        }
        catch (SQLException ex)
        {
            errorLabel.setText("Could not register. That email may already be in use.");
        }
        finally
        {
            Arrays.fill(password, '\0');
            Arrays.fill(confirm, '\0');
        }
    }

    private void clearFields()
    {
        emailField.setText("");
        firstNameField.setText("");
        lastNameField.setText("");
        passwordField.setText("");
        confirmField.setText("");
        errorLabel.setText(" ");
    }
}
