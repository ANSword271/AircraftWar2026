package edu.hitsz.presentation.common;

/**
 * 一次性事件包装器，避免 Activity 因配置变化重复处理同一导航事件。
 */
public final class Event<T> {

    private final T content;
    private boolean handled;

    public Event(T content) {
        if (content == null) {
            throw new IllegalArgumentException("事件内容不能为空");
        }
        this.content = content;
    }

    /**
     * 未消费时返回事件内容，并将事件标记为已处理。
     */
    public synchronized T getContentIfNotHandled() {
        if (handled) {
            return null;
        }
        handled = true;
        return content;
    }

    public T peekContent() {
        return content;
    }
}