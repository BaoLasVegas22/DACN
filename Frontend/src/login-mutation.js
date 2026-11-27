/** Integrate the real login service once its API and session contract are known. */
export function loginMutationOptions(onLogin) {
  return {
    mutationKey: ['auth', 'login'],
    mutationFn: async payload => {
      if (typeof onLogin !== 'function') {
        throw new Error('Login service is not configured.');
      }
      await onLogin(payload);
      // Session handling belongs to the integration; do not cache tokens here.
      return null;
    },
    retry: false,
    networkMode: 'always',
    gcTime: 0,
  };
}
