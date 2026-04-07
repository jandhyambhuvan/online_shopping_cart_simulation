import java.sql.*;
import java.util.*;

// ================= MAIN =================
public class onlineShoppingSimulation {

    static int currentUserId = -1; // GLOBAL

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        while (true) {
            System.out.println("\n===== LOGIN MENU =====");
            System.out.println("1. Register");
            System.out.println("2. Login");
            System.out.println("3. Exit");
            System.out.print("Enter choice: ");

            int choice = sc.nextInt();
            sc.nextLine();

            switch (choice) {

                case 1:
                    register(sc);
                    break;

                case 2:
                    int userId = login(sc);

                    if (userId != -1) {
                        System.out.println("Login Successful!");
                        currentUserId = userId;
                        ShoppingSimulation.start();
                    } else {
                        System.out.println("Invalid Credentials!");
                    }
                    break;

                case 3:
                    System.out.println("Exiting...\nThank you for shopping with us!");
                    System.exit(0);

                default:
                    System.out.println("Invalid choice!");
            }
        }
    }

    // ================= REGISTER =================
    public static void register(Scanner sc) {
        try (Connection con = DBConnection.getConnection()) {

            System.out.print("Enter username: ");
            String username = sc.nextLine();

            System.out.print("Enter password: ");
            String password = sc.nextLine();

            int userId = new Random().nextInt(10000);

            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO users VALUES (?, ?, ?)");

            ps.setInt(1, userId);
            ps.setString(2, username);
            ps.setString(3, password);

            ps.executeUpdate();

            System.out.println("Registration Successful!");

        } catch (Exception e) {
            System.out.println("Username already exists!");
        }
    }

    // ================= LOGIN =================
    public static int login(Scanner sc) {
        try (Connection con = DBConnection.getConnection()) {

            System.out.print("Enter username: ");
            String username = sc.nextLine();

            System.out.print("Enter password: ");
            String password = sc.nextLine();

            PreparedStatement ps = con.prepareStatement(
                    "SELECT user_id FROM users WHERE username=? AND password=?");

            ps.setString(1, username);
            ps.setString(2, password);

            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                return rs.getInt("user_id");
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return -1;
    }
}


// ================= DB =================
class DBConnection {
    public static Connection getConnection() {
        try {
            Class.forName("oracle.jdbc.driver.OracleDriver");
            return DriverManager.getConnection(
                    "jdbc:oracle:thin:@localhost:1521:xe",
                    "system",
                    "123456");
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }
}


// ================= PRODUCT =================
class ProductModule {
    public static void displayProducts() {
        try (Connection con = DBConnection.getConnection();
             Statement stmt = con.createStatement()) {

            ResultSet rs = stmt.executeQuery("SELECT * FROM products");

            System.out.println("\n---- Products ----");
            while (rs.next()) {
                System.out.println(
                        rs.getInt("product_id") + " | " +
                        rs.getString("name") + " | Rs." +
                        rs.getDouble("price") + " | Stock: " +
                        rs.getInt("stock"));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}


// ================= CART =================
class CartModule {

    private static Map<Integer, Integer> cart = new HashMap<>();

    public static void addToCart(int productId, int qty) {

        try (Connection con = DBConnection.getConnection()) {

            PreparedStatement ps = con.prepareStatement(
                    "SELECT stock FROM products WHERE product_id=?");

            ps.setInt(1, productId);
            ResultSet rs = ps.executeQuery();

            if (!rs.next()) {
                System.out.println("Product not found!");
                return;
            }

            int stock = rs.getInt("stock");

            if (qty > stock) {
                System.out.println("Not enough stock!");
                return;
            }

            cart.put(productId, cart.getOrDefault(productId, 0) + qty);
            System.out.println("Added to cart!");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void removeFromCart() {

        Scanner sc = new Scanner(System.in);

        if (cart.isEmpty()) {
            System.out.println("Cart is empty!");
            return;
        }

        System.out.println("\n---- Remove From Cart ----");
        System.out.println("1. Remove Selected Item");
        System.out.println("2. Clear Entire Cart");
        System.out.print("Enter choice: ");
        int choice = sc.nextInt();

        switch (choice) {

            case 1:
                while (true) {
                    System.out.print("Enter Product ID to remove (0 to stop): ");
                    int pid = sc.nextInt();

                    if (pid == 0) break;

                    if (!cart.containsKey(pid)) {
                        System.out.println("Product not in cart!");
                        continue;
                    }

                    System.out.print("Enter quantity to remove: ");
                    int qty = sc.nextInt();

                    int currentQty = cart.get(pid);

                    if (qty >= currentQty) {
                        cart.remove(pid);
                        System.out.println("Item removed completely!");
                    } else {
                        cart.put(pid, currentQty - qty);
                        System.out.println("Quantity updated!");
                    }
                }
                break;

            case 2:
                cart.clear();
                System.out.println("Cart cleared successfully!");
                break;

            default:
                System.out.println("Invalid choice!");
        }
    }

    public static void viewCart() {

        Map<Integer, Integer> cart = getCart();

        if (cart.isEmpty()) {
            System.out.println("Cart is empty!");
            return;
        }

        try (Connection con = DBConnection.getConnection()) {

            System.out.println("\n---- Your Cart ----");

            double total = 0;

            for (Map.Entry<Integer, Integer> entry : cart.entrySet()) {

                PreparedStatement ps = con.prepareStatement(
                        "SELECT name, price FROM products WHERE product_id=?");

                ps.setInt(1, entry.getKey());
                ResultSet rs = ps.executeQuery();

                if (rs.next()) {

                    String name = rs.getString("name");
                    double price = rs.getDouble("price");
                    int qty = entry.getValue();

                    double subTotal = price * qty;
                    total += subTotal;

                    System.out.println(
                            "Product ID: " + entry.getKey() +
                            " | " + name +
                            " | Price: Rs." + price +
                            " | Qty: " + qty +
                            " | Subtotal: Rs." + subTotal
                    );
                }
            }

            System.out.println("---------------------------");
            System.out.println("Total Cart Value: Rs." + total);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static Map<Integer, Integer> getCart() {
        return cart;
    }

    public static void clearCart() {
        cart.clear();
    }
}


// ================= CHECKOUT =================
class CheckoutModule {

    static double userBalance = 100000;

    public static void checkout() {

        Scanner sc = new Scanner(System.in);
        Map<Integer, Integer> cart = CartModule.getCart();

        if (cart.isEmpty()) {
            System.out.println("Cart is empty!");
            return;
        }

        try (Connection con = DBConnection.getConnection()) {

            // Step 1: Show Cart
            System.out.println("\n---- Your Cart ----");

            for (Map.Entry<Integer, Integer> entry : cart.entrySet()) {

                PreparedStatement ps = con.prepareStatement(
                        "SELECT name, price FROM products WHERE product_id=?");

                ps.setInt(1, entry.getKey());
                ResultSet rs = ps.executeQuery();

                if (rs.next()) {
                    System.out.println(
                            "Product ID: " + entry.getKey() +
                            " | " + rs.getString("name") +
                            " | Price: Rs. " + rs.getDouble("price") +
                            " | Quantity: " + entry.getValue()
                    );
                }
            }

            // Step 2: Selection
            System.out.println("\n1. Buy Selected Items");
            System.out.println("2. Buy Entire Cart");
	        System.out.print("Enter choice: ");
            int selectChoice = sc.nextInt();

            Map<Integer, Integer> selectedItems = new HashMap<>();

            if (selectChoice == 2) {
                selectedItems.putAll(cart);
            } 
            else if (selectChoice == 1) {

                while (true) {
                    System.out.print("Enter Product ID (0 to finish): ");
                    int pid = sc.nextInt();

                    if (pid == 0) break;

                    if (!cart.containsKey(pid)) {
                        System.out.println("Not in cart!");
                        continue;
                    }

                    System.out.print("Enter quantity: ");
                    int qty = sc.nextInt();

                    if (qty > cart.get(pid)) {
                        System.out.println("Not enough quantity!");
                        continue;
                    }

                    selectedItems.put(pid, qty);
                }

                if (selectedItems.isEmpty()) {
                    System.out.println("No items selected!");
                    return;
                }

            } else {
                System.out.println("Invalid choice!");
                return;
            }

            // Step 3: Calculate total
            double total = 0;

            for (Map.Entry<Integer, Integer> entry : selectedItems.entrySet()) {

                PreparedStatement ps = con.prepareStatement(
                        "SELECT price FROM products WHERE product_id=?");

                ps.setInt(1, entry.getKey());
                ResultSet rs = ps.executeQuery();

                if (rs.next()) {
                    total += rs.getDouble("price") * entry.getValue();
                }
            }

            System.out.println("\nTotal: Rs." + total);

            // Step 4: Payment
            System.out.println("1. Online Payment\n2. Cash on Delivery");
	        System.out.print("Enter choice: ");
            int pay = sc.nextInt();

            if (pay == 1) {
                if (userBalance < total) {
                    System.out.println("Insufficient Balance!");
                    return;
                }
                userBalance -= total;
                System.out.println("Payment Successful!");
            } else if (pay == 2) {
                System.out.println("COD Selected");
            } else {
                System.out.println("Invalid choice");
                return;
            }

            // Step 5: Insert Order
            PreparedStatement orderStmt = con.prepareStatement(
                    "INSERT INTO orders (order_id, order_date, total_amount, user_id) VALUES (order_seq.NEXTVAL, SYSDATE, ?, ?)");

            orderStmt.setDouble(1, total);
            orderStmt.setInt(2, onlineShoppingSimulation.currentUserId);
            orderStmt.executeUpdate();

            // Get Order ID
            Statement stmt = con.createStatement();
            ResultSet rs1 = stmt.executeQuery("SELECT order_seq.CURRVAL FROM dual");

            int orderId = 0;
            if (rs1.next()) {
                orderId = rs1.getInt(1);
            }

            // Step 6: Insert items + update stock
            for (Map.Entry<Integer, Integer> entry : selectedItems.entrySet()) {

                PreparedStatement ps = con.prepareStatement(
                        "SELECT price, stock FROM products WHERE product_id=?");

                ps.setInt(1, entry.getKey());
                ResultSet rs2 = ps.executeQuery();

                if (rs2.next()) {

                    double price = rs2.getDouble("price");
                    int stock = rs2.getInt("stock");

                    // Insert order item
                    PreparedStatement itemStmt = con.prepareStatement(
                            "INSERT INTO order_items VALUES (?, ?, ?, ?, ?)");

                    itemStmt.setInt(1, new Random().nextInt(10000)); // optional
                    itemStmt.setInt(2, orderId);
                    itemStmt.setInt(3, entry.getKey());
                    itemStmt.setInt(4, entry.getValue());
                    itemStmt.setDouble(5, price);

                    itemStmt.executeUpdate();

                    // Update stock
                    PreparedStatement updateStock = con.prepareStatement(
                            "UPDATE products SET stock=? WHERE product_id=?");

                    updateStock.setInt(1, stock - entry.getValue());
                    updateStock.setInt(2, entry.getKey());
                    updateStock.executeUpdate();

                    // Update cart
                    int remaining = cart.get(entry.getKey()) - entry.getValue();

                    if (remaining == 0)
                        cart.remove(entry.getKey());
                    else
                        cart.put(entry.getKey(), remaining);
                }
            }

            System.out.println("\nOrder Placed Successfully!");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

// ================= ORDERS =================
class OrderModule {

    public static void viewOrders() {

        try (Connection con = DBConnection.getConnection()) {

            PreparedStatement ps = con.prepareStatement(
                    "SELECT * FROM orders WHERE user_id=?");

            ps.setInt(1, onlineShoppingSimulation.currentUserId);

            ResultSet rs = ps.executeQuery();

            System.out.println("\n---- Your Orders ----");

            while (rs.next()) {
                System.out.println(
                        "Order Id: " + rs.getInt("order_id") + " | " +
                        rs.getDate("order_date") + " | Rs." +
                        rs.getDouble("total_amount"));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}


// ================= SHOPPING =================
class ShoppingSimulation {

    public static void start() {

        Scanner sc = new Scanner(System.in);
        int choice;

        do {
            System.out.println("\n--- MENU ---");
            System.out.println("1. View Products");
            System.out.println("2. Add to Cart");
            System.out.println("3. View Cart");        
            System.out.println("4. Remove From Cart"); 
            System.out.println("5. Checkout");
            System.out.println("6. View My Orders");
            System.out.println("7. Logout");
            System.out.print("Enter choice: ");
	    
            choice = sc.nextInt();

            switch (choice) {

                case 1:
                    ProductModule.displayProducts();
                    break;

                case 2:
                    System.out.print("Product ID: ");
                    int id = sc.nextInt();
                    System.out.print("Quantity: ");
                    int q = sc.nextInt();
                    CartModule.addToCart(id, q);
                    break;

                case 3:
                    CartModule.viewCart();  
                    break;

                case 4:
                    CartModule.removeFromCart(); 
                    break;

                case 5:
                    CheckoutModule.checkout();
                    break;

                case 6:
                    OrderModule.viewOrders();
                    break;

                case 7:
                    onlineShoppingSimulation.currentUserId = -1;
                    System.out.println("Logged out!");
                    break;

                default:
                System.out.println("Invaid Choice!");
                break;
            }

        } while (choice != 7);
    }
}
