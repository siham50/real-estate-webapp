import React from 'react';

export default function Pagination({ page, count, onChange }) {
  if (count <= 1) return null;
  return (
    <nav className="listing-pagination" aria-label="Pages des annonces">
      {Array.from({ length: count }, (_, index) => (
        <button type="button" key={index + 1} aria-label={`Page ${index + 1}`}
          aria-current={page === index + 1 ? 'page' : undefined}
          onClick={() => onChange(index + 1)}>{index + 1}</button>
      ))}
    </nav>
  );
}
