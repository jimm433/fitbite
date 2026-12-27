// 網頁用的 Firebase 設定。這些值本來就會公開在網頁裡，不是密碼；
// 真正的保護是 firebase/firestore.rules，以及金鑰只允許從正式網址使用。
export const FIREBASE = {
  apiKey: 'AIzaSyDzLfLvlUU8Cc8fbPkQqGF1uivctYTNa_4',
  projectId: 'fitbiteapp-234a4',
  appId: '1:535874451450:web:ccff34bb012855a4de5643',
  messagingSenderId: '535874451450',
}
export const GOOGLE_CLIENT_ID = '535874451450-g6r24k8c247ndqomuivmqcueq3ojhiqm.apps.googleusercontent.com'
/** 即時通知的小程式（push/Code.js）。 */
export const PUSH_URL = 'https://script.google.com/macros/s/AKfycbwBzjGxP24qnLJnqwxzX2EfCsiB_WKexIGcVSbAaTZ1GzWEIgEEAT9aX-HcFknE24q7/exec'
export const SITE = 'https://jimm433.github.io/fitbite/'
