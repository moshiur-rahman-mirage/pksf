// Tiny toast store. Callable from anywhere (components, api code, event handlers):
let toasts = [];
let nextId = 1;
const listeners = new Set();

function emit() {
    listeners.forEach((l) => l());
}

function remove(id) {
    toasts = toasts.filter((t) => t.id !== id);
    emit();
}

function add(type, message, duration) {
    const id = nextId++;
    toasts = [...toasts, { id, type, message }];
    emit();
    setTimeout(() => remove(id), duration); // auto-dismiss
    return id;
}

export const toast = {
    success: (message) => add("success", message, 4000),
    error: (message) => add("error", message, 6000), // errors stay a bit longer
    info: (message) => add("info", message, 4000),
    dismiss: remove,
};

// for useSyncExternalStore
export function subscribe(listener) {
    listeners.add(listener);
    return () => listeners.delete(listener);
}

export function getToasts() {
    return toasts;
}
