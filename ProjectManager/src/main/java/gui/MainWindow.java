package gui;

import auth.AuthenticatedSession;
import models.Password;

import javax.swing.*;
import java.awt.CardLayout;
import java.awt.Insets;

import database.DatabaseConnection;
import java.nio.file.Path;
import com.formdev.flatlaf.FlatDarculaLaf;

/** The app window. Swaps between screens and holds the logged-in session. */
public class MainWindow extends JFrame
{
    private static final long serialVersionUID = 1L;

    private final CardLayout cards = new CardLayout();
    private final JPanel container = new JPanel(cards);
    private final EntryPanel entryPanel = new EntryPanel(this);
    private final EntryFormPanel entryFormPanel = new EntryFormPanel(this);
    private AuthenticatedSession session;

    public static void main(String[] args)
    {
        try {
            FlatDarculaLaf.setup();
            
            UIManager.put("ScrollBar.thumbArc", 999);
            UIManager.put("ScrollBar.thumbInsets", new Insets( 2, 2, 2, 2 ) );
        	
        	DatabaseConnection.setDatabasePath(Path.of("passwordmanager.db"));
            FlatDarculaLaf.updateUI();
        	
        } catch (Exception e) {
            e.printStackTrace();
        }
        SwingUtilities.invokeLater(() -> new MainWindow().setVisible(true));
    }

    public MainWindow()
    {
        setTitle("Password Manager");
        setSize(720, 480);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        container.add(new LoginPanel(this), "login");
        container.add(new RegisterPanel(this), "register");
        container.add(new DashboardPanel(this), "dashboard");
        container.add(entryPanel, "entry");
        container.add(entryFormPanel, "entryForm");
        add(container);
        showPanel("login");
    }

    public void showPanel(String name)
    {
        cards.show(container, name);
    }

    public void showEntry(Password entry)
    {
        entryPanel.showEntry(entry);
        showPanel("entry");
    }

    /** Pass null to create a new entry. */
    public void showEntryForm(Password entry)
    {
        entryFormPanel.load(entry);
        showPanel("entryForm");
    }

    public void setSession(AuthenticatedSession session)
    {
        this.session = session;
    }

    public AuthenticatedSession getSession()
    {
        return session;
    }

    public void logout()
    {
        if (session != null)
        {
            session.lock();
        }

        session = null;
        showPanel("login");
    }
}
