package com.kzjy.mobackup.core;

import java.util.ArrayDeque;
import java.util.Deque;
import javax.annotation.Nullable;

import net.minecraft.world.entity.player.Player;

/**
 * 拾取上下文
 * 使用堆疊保存當前執行緒中正在拾取物品的玩家實例，
 * 避免巢狀拾取覆寫外層上下文，並確保在事件結束後完全釋放參考。
 */
public final class PickupContext {
    private static final ThreadLocal<Deque<Player>> STACK = new ThreadLocal<>();

    public static void push(@Nullable Player player) {
        if (player == null) return;
        Deque<Player> deque = STACK.get();
        if (deque == null) {
            deque = new ArrayDeque<>(2);
            STACK.set(deque);
        }
        deque.push(player);
    }

    @Nullable
    public static Player current() {
        Deque<Player> deque = STACK.get();
        return (deque != null && !deque.isEmpty()) ? deque.peek() : null;
    }

    public static void pop() {
        Deque<Player> deque = STACK.get();
        if (deque == null) return;
        if (!deque.isEmpty()) {
            deque.pop();
        }
        if (deque.isEmpty()) {
            STACK.remove();
        }
    }

    private PickupContext() {}
}
