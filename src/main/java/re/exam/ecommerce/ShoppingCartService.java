package re.exam.ecommerce;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

class Product {
    private Long id;
    private String name;
    private double price;
    private int stock;

    public Product(Long id, String name, double price, int stock) {
        this.id = id; this.name = name; this.price = price; this.stock = stock;
    }
    public Long getId() { return id; }
    public String getName() { return name; }
    public double getPrice() { return price; }
    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }
}

class CartItem {
    private Long productId;
    private int quantity;

    public CartItem(Long productId, int quantity) {
        this.productId = productId; this.quantity = quantity;
    }
    public Long getProductId() { return productId; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
}

class ShoppingCart {
    private Long id;
    private Long userId;
    private List<CartItem> items;

    public ShoppingCart(Long userId) {
        this.userId = userId; this.items = new ArrayList<>();
    }
    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public List<CartItem> getItems() { return items; }
    public void setId(Long id) { this.id = id; }

    public Optional<CartItem> findItemByProductId(Long productId) {
        return items.stream().filter(i -> i.getProductId().equals(productId)).findFirst();
    }
    public void addItem(CartItem item) { this.items.add(item); }
    public void removeItem(CartItem item) { this.items.remove(item); }
}

interface ProductRepository {
    Product findById(Long id);
    void save(Product product);
}

interface CartRepository {
    Optional<ShoppingCart> findByUserId(Long userId);
    ShoppingCart save(ShoppingCart cart);
}

public class ShoppingCartService {
    private final ProductRepository productRepository;
    private final CartRepository cartRepository;

    public ShoppingCartService(ProductRepository productRepository, CartRepository cartRepository) {
        this.productRepository = productRepository;
        this.cartRepository = cartRepository;
    }

    public ShoppingCart addProductToCart(Long userId, Long productId, int quantity) {
        if (quantity <= 0) throw new IllegalArgumentException("Quantity must be positive");

        Product product = productRepository.findById(productId);
        if (product == null) throw new IllegalArgumentException("Product not found");

        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> new ShoppingCart(userId));

        Optional<CartItem> existingItem = cart.findItemByProductId(productId);
        int currentQty = existingItem.map(CartItem::getQuantity).orElse(0);
        int totalQty = currentQty + quantity;

        if (product.getStock() < totalQty)
            throw new IllegalStateException("Not enough stock for product: " + product.getName());

        if (existingItem.isPresent()) {
            existingItem.get().setQuantity(totalQty);
        } else {
            cart.addItem(new CartItem(productId, quantity));
        }
        return cartRepository.save(cart);
    }

    public ShoppingCart updateProductQuantity(Long userId, Long productId, int newQuantity) {
        if (newQuantity <= 0) throw new IllegalArgumentException("Quantity must be positive");

        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Cart not found for user: " + userId));

        CartItem item = cart.findItemByProductId(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found in cart: " + productId));

        Product product = productRepository.findById(productId);
        if (product == null) throw new IllegalArgumentException("Product not found in database: " + productId);

        if (product.getStock() < newQuantity)
            throw new IllegalStateException("Not enough stock for product: " + product.getName());

        item.setQuantity(newQuantity);
        return cartRepository.save(cart);
    }

    public ShoppingCart removeProductFromCart(Long userId, Long productId) {
        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Cart not found for user: " + userId));

        CartItem item = cart.findItemByProductId(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found in cart: " + productId));

        cart.removeItem(item);
        return cartRepository.save(cart);
    }
}

