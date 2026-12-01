import { createContext, useContext, useEffect, useState } from 'react';

const CartContext = createContext(null);

export function CartProvider({ children }) {
  const [items, setItems] = useState(() => {
    try {
      const saved = localStorage.getItem('sc_cart');
      return saved ? JSON.parse(saved) : [];
    } catch {
      return [];
    }
  });

  useEffect(() => {
    localStorage.setItem('sc_cart', JSON.stringify(items));
  }, [items]);

  const addItem = (food) => {
    setItems((prev) => {
      const existing = prev.find((i) => i.foodItemId === food.id);
      if (existing) {
        return prev.map((i) =>
          i.foodItemId === food.id ? { ...i, quantity: i.quantity + 1 } : i
        );
      }
      return [
        ...prev,
        {
          foodItemId: food.id,
          name: food.name,
          price: Number(food.price),
          category: food.category,
          compulsoryPayment: Boolean(food.compulsoryPayment),
          quantity: 1,
        },
      ];
    });
  };

  const updateQuantity = (foodItemId, quantity) => {
    if (quantity <= 0) {
      removeItem(foodItemId);
      return;
    }
    setItems((prev) =>
      prev.map((i) => (i.foodItemId === foodItemId ? { ...i, quantity } : i))
    );
  };

  const removeItem = (foodItemId) => {
    setItems((prev) => prev.filter((i) => i.foodItemId !== foodItemId));
  };

  const clearCart = () => setItems([]);

  const syncWithMenu = (menuList) => {
    const byId = new Map(menuList.map((m) => [m.id, m]));
    setItems((prev) =>
      prev.map((ci) => {
        const fresh = byId.get(ci.foodItemId);
        return fresh
          ? {
              ...ci,
              name: fresh.name,
              price: Number(fresh.price),
              available: fresh.available,
              compulsoryPayment: Boolean(fresh.compulsoryPayment),
            }
          : { ...ci, available: false };
      })
    );
  };

  const totalCount = items.reduce((acc, i) => acc + i.quantity, 0);
  const subtotal = items.reduce((acc, i) => acc + i.price * i.quantity, 0);

  return (
    <CartContext.Provider
      value={{
        items,
        addItem,
        updateQuantity,
        removeItem,
        clearCart,
        syncWithMenu,
        totalCount,
        subtotal,
      }}
    >
      {children}
    </CartContext.Provider>
  );
}

export function useCart() {
  return useContext(CartContext);
}
