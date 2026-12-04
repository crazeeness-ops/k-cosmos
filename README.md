# K-Cosmos (케이 코스모스)

우주 테마 매치-3 게임. 게임 전체가 `www/index.html` 한 파일에 들어 있습니다.

## 웹으로 테스트
`main`에 푸시하면 GitHub Pages로 자동 배포됩니다.
(저장소 Settings → Pages → Source를 "GitHub Actions"로 한 번 설정해야 합니다.)

## 안드로이드 APK
`main`에 푸시하면 Actions가 디버그 APK를 만들어 **Actions → 실행 기록 → Artifacts**에 올립니다.
스토어 출시용 서명 AAB는 서명 키를 저장소 Secrets에 넣은 뒤 별도 단계로 만듭니다.

## iOS
Mac에서:
```
npm install
npx cap add ios
npx cap sync ios
npx cap open ios
```
Xcode에서 서명 후 App Store Connect로 업로드합니다.

## 게임 수정 후
`www/index.html`을 바꾸고 커밋·푸시하면 웹과 APK가 다시 만들어집니다.
