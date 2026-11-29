/**
 * Swing GUI (branch {@code feature/ui}).
 * <ul>
 *   <li>MainFrame with tabs: Transactions, Budgets, Reports</li>
 *   <li>Add/edit dialog: validates input, shows InvalidTransactionException message in JOptionPane</li>
 *   <li>Observer pattern: table refreshes when transactions change</li>
 *   <li>Long tasks (currency fetch, CSV import) run off the EDT via SwingWorker</li>
 * </ul>
 */
package fintrack.ui;
