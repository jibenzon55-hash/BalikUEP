/** Says that something failed. */
export default function Message({ children }) {
  return (
    <p role="alert" className="rounded-md border border-danger px-3 py-2 text-danger">
      {children}
    </p>
  );
}
