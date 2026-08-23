'use client';

export default function Footer() {
  return (
    <footer className="max-w-7xl mx-auto px-6 py-12 border-t border-white/5 text-center">
      <p className="text-mango-muted text-xs uppercase tracking-[0.2em]">
        Mango Network Protection © {new Date().getFullYear()}. Protecting <span className="text-mango-accent">14,281</span> Active Nodes.
      </p>
    </footer>
  );
}
