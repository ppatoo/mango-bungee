import { Suspense } from 'react';
import LookupPage from './LookupClient';

export default function Page() {
  return (
    <Suspense fallback={
      <div className="flex items-center justify-center min-h-[60vh] text-[#555]">
        Loading player lookup...
      </div>
    }>
      <LookupPage />
    </Suspense>
  );
}
