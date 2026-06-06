import { defineStore } from 'pinia';
export const useElectionPrivateKeyStore = defineStore('electionKey', {
    state: () => ({
        privateKey: null,
    }),
    actions: {
        setPrivateKey(key) {
            this.privateKey = key;
        },
        clearPrivateKey() {
            this.privateKey = null;
        }
    },
});