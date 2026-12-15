let accessToken: string | null = null

let refreshToken: string | null = null

export const tokenStore = {
    getAccessToken():string | null{
        return accessToken
    },
    setAccessToken(token: string): void {
        accessToken = token
    },
    getRefreshToken(): string | null {
        return refreshToken
    },

    setRefreshToken(token: string): void {
        refreshToken = token
    },
    clear(): void {
        accessToken = null
        refreshToken = null
    },
}