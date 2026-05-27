package re.exam.ecommerce;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShoppingCartServiceTest {

    @Mock private ProductRepository productRepository;
    @Mock private CartRepository cartRepository;
    @InjectMocks private ShoppingCartService service;

    private Product laptop;
    private ShoppingCart cart;

    @BeforeEach
    void setUp() {
        laptop = new Product(1L, "Laptop", 1200.0, 10);
        cart = new ShoppingCart(100L);
    }

    // ===== addProductToCart =====

    @Test
    @DisplayName("1. Add new product to empty cart - Happy Path")
    void addProduct_NewProduct_Success() {
        when(productRepository.findById(1L)).thenReturn(laptop);
        when(cartRepository.findByUserId(100L)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(ShoppingCart.class))).thenReturn(cart);

        ShoppingCart result = service.addProductToCart(100L, 1L, 3);

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getQuantity()).isEqualTo(3);
        verify(cartRepository).save(cart);
    }

    @Test
    @DisplayName("2. Add existing product - quantity increases")
    void addProduct_ExistingProduct_QuantityIncreases() {
        cart.addItem(new CartItem(1L, 2));
        when(productRepository.findById(1L)).thenReturn(laptop);
        when(cartRepository.findByUserId(100L)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(ShoppingCart.class))).thenReturn(cart);

        service.addProductToCart(100L, 1L, 3);

        assertThat(cart.getItems().get(0).getQuantity()).isEqualTo(5);
    }

    @Test
    @DisplayName("3. Add product not found - throws exception")
    void addProduct_NotFound_ThrowsException() {
        when(productRepository.findById(99L)).thenReturn(null);

        assertThatThrownBy(() -> service.addProductToCart(100L, 99L, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Product not found");
    }

    @Test
    @DisplayName("4. Add product exceeds stock - throws exception")
    void addProduct_ExceedsStock_ThrowsException() {
        when(productRepository.findById(1L)).thenReturn(laptop); // stock=10
        when(cartRepository.findByUserId(100L)).thenReturn(Optional.of(cart));

        assertThatThrownBy(() -> service.addProductToCart(100L, 1L, 15))
                .isInstanceOf(IllegalStateException.class);

        verify(cartRepository, never()).save(any());
    }

    @Test
    @DisplayName("5. Add product with quantity <= 0 - throws exception")
    void addProduct_ZeroQuantity_ThrowsException() {
        assertThatThrownBy(() -> service.addProductToCart(100L, 1L, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("6. Add product to non-existing cart - creates new cart")
    void addProduct_NoCart_CreatesNewCart() {
        when(productRepository.findById(1L)).thenReturn(laptop);
        when(cartRepository.findByUserId(200L)).thenReturn(Optional.empty());
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(i -> i.getArgument(0));

        ShoppingCart result = service.addProductToCart(200L, 1L, 2);

        assertThat(result.getUserId()).isEqualTo(200L);
        assertThat(result.getItems()).hasSize(1);
        verify(cartRepository).save(any(ShoppingCart.class));
    }

    // ===== updateProductQuantity =====

    @Test
    @DisplayName("7. Update quantity - Happy Path")
    void updateQuantity_Valid_Success() {
        cart.addItem(new CartItem(1L, 3));
        when(cartRepository.findByUserId(100L)).thenReturn(Optional.of(cart));
        when(productRepository.findById(1L)).thenReturn(laptop);
        when(cartRepository.save(any(ShoppingCart.class))).thenReturn(cart);

        service.updateProductQuantity(100L, 1L, 5);

        assertThat(cart.findItemByProductId(1L).get().getQuantity()).isEqualTo(5);
    }

    @Test
    @DisplayName("8. Update quantity exceeds new stock (race condition)")
    void updateQuantity_ExceedsReducedStock_ThrowsException() {
        cart.addItem(new CartItem(1L, 5));
        laptop.setStock(4); // stock giảm do người khác mua
        when(cartRepository.findByUserId(100L)).thenReturn(Optional.of(cart));
        when(productRepository.findById(1L)).thenReturn(laptop);

        assertThatThrownBy(() -> service.updateProductQuantity(100L, 1L, 7))
                .isInstanceOf(IllegalStateException.class);

        verify(cartRepository, never()).save(any());
    }

    @Test
    @DisplayName("9. Update - cart not found")
    void updateQuantity_CartNotFound_ThrowsException() {
        when(cartRepository.findByUserId(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateProductQuantity(999L, 1L, 2))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ===== removeProductFromCart =====

    @Test
    @DisplayName("10. Remove product - Happy Path")
    void removeProduct_Exists_Success() {
        CartItem item = new CartItem(1L, 3);
        cart.addItem(item);
        when(cartRepository.findByUserId(100L)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(ShoppingCart.class))).thenReturn(cart);

        ShoppingCart result = service.removeProductFromCart(100L, 1L);

        assertThat(result.getItems()).isEmpty();
        verify(cartRepository).save(cart);
    }

    @Test
    @DisplayName("11. Remove product not in cart - throws exception")
    void removeProduct_NotInCart_ThrowsException() {
        when(cartRepository.findByUserId(100L)).thenReturn(Optional.of(cart));

        assertThatThrownBy(() -> service.removeProductFromCart(100L, 99L))
                .isInstanceOf(IllegalArgumentException.class);
    }
}

