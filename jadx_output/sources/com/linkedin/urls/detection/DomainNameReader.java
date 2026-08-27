package com.linkedin.urls.detection;

/* loaded from: classes.dex */
public class DomainNameReader {
    private StringBuilder _buffer;
    private final CharacterHandler _characterHandler;
    private String _current;
    private UrlDetectorOptions _options;
    private final InputTextReader _reader;
    private int _dots = 0;
    private int _currentLabelLength = 0;
    private int _topLevelLength = 0;
    private int _startDomainName = 0;
    private boolean _numeric = false;
    private boolean _seenBracket = false;
    private boolean _seenCompleteBracketSet = false;
    private boolean _zoneIndex = false;

    interface CharacterHandler {
        void addCharacter(char c);
    }

    public enum ReaderNextState {
        InvalidDomainName,
        ValidDomainName,
        ReadFragment,
        ReadPath,
        ReadPort,
        ReadQueryString,
        ReadUserPass
    }

    public DomainNameReader(InputTextReader inputTextReader, StringBuilder sb, String str, UrlDetectorOptions urlDetectorOptions, CharacterHandler characterHandler) {
        this._buffer = sb;
        this._current = str;
        this._reader = inputTextReader;
        this._options = urlDetectorOptions;
        this._characterHandler = characterHandler;
    }

    private ReaderNextState readCurrent() {
        int i;
        String str = this._current;
        if (str != null) {
            if (str.length() == 1 && CharUtils.isDot(this._current.charAt(0))) {
                return ReaderNextState.InvalidDomainName;
            }
            if (this._current.length() == 3 && this._current.equalsIgnoreCase("%2e")) {
                return ReaderNextState.InvalidDomainName;
            }
            this._startDomainName = this._buffer.length() - this._current.length();
            this._numeric = true;
            char[] charArray = this._current.toCharArray();
            int length = charArray.length;
            boolean z = length > 2 && charArray[0] == '0' && (charArray[1] == 'x' || charArray[1] == 'X');
            int i2 = z ? 2 : 0;
            boolean z2 = z;
            boolean z3 = false;
            int i3 = 0;
            while (i2 < length && !z3) {
                char c = charArray[i2];
                this._currentLabelLength++;
                int i4 = this._currentLabelLength;
                this._topLevelLength = i4;
                if (i4 > 64) {
                    return ReaderNextState.InvalidDomainName;
                }
                if (CharUtils.isDot(c)) {
                    this._dots++;
                    this._currentLabelLength = 0;
                } else if (c == '[') {
                    this._seenBracket = true;
                    this._numeric = false;
                } else {
                    if (c == '%' && (i = i2 + 2) < length) {
                        int i5 = i2 + 1;
                        if (CharUtils.isHex(charArray[i5]) && CharUtils.isHex(charArray[i])) {
                            if (charArray[i5] == '2' && charArray[i] == 'e') {
                                this._dots++;
                                this._currentLabelLength = 0;
                            } else {
                                this._numeric = false;
                            }
                            i2 = i;
                        }
                    }
                    if (z2) {
                        if (!CharUtils.isHex(c)) {
                            this._numeric = false;
                            i2--;
                            z2 = false;
                        }
                    } else if (CharUtils.isAlpha(c) || c == '-' || c >= 192) {
                        this._numeric = false;
                    } else if (!CharUtils.isNumeric(c) && !this._options.hasFlag(UrlDetectorOptions.ALLOW_SINGLE_LEVEL_DOMAIN)) {
                        this._currentLabelLength = 0;
                        this._topLevelLength = 0;
                        this._numeric = true;
                        this._dots = 0;
                        i3 = i2 + 1;
                        z3 = true;
                    }
                }
                i2++;
            }
            if (i3 > 0) {
                if (i3 < this._current.length()) {
                    StringBuilder sb = this._buffer;
                    sb.replace(0, sb.length(), this._current.substring(i3));
                    this._startDomainName = 0;
                }
                if (i3 >= this._current.length() || this._buffer.toString().equals(".")) {
                    return ReaderNextState.InvalidDomainName;
                }
            }
        } else {
            this._startDomainName = this._buffer.length();
        }
        return ReaderNextState.ValidDomainName;
    }

    public ReaderNextState readDomainName() {
        if (readCurrent() == ReaderNextState.InvalidDomainName) {
            return ReaderNextState.InvalidDomainName;
        }
        boolean z = false;
        while (!z && !this._reader.eof()) {
            char read = this._reader.read();
            if (read == '/') {
                return checkDomainNameValid(ReaderNextState.ReadPath, Character.valueOf(read));
            }
            if (read == ':' && (!this._seenBracket || this._seenCompleteBracketSet)) {
                return checkDomainNameValid(ReaderNextState.ReadPort, Character.valueOf(read));
            }
            if (read == '?') {
                return checkDomainNameValid(ReaderNextState.ReadQueryString, Character.valueOf(read));
            }
            if (read == '#') {
                return checkDomainNameValid(ReaderNextState.ReadFragment, Character.valueOf(read));
            }
            if (read == '@') {
                this._reader.goBack();
                return ReaderNextState.ReadUserPass;
            }
            if (CharUtils.isDot(read) || (read == '%' && this._reader.canReadChars(2) && this._reader.peek(2).equalsIgnoreCase("2e"))) {
                if (this._currentLabelLength < 1) {
                    z = true;
                } else {
                    this._buffer.append(read);
                    if (!CharUtils.isDot(read)) {
                        this._buffer.append(this._reader.read());
                        this._buffer.append(this._reader.read());
                    }
                    if (!this._zoneIndex) {
                        this._dots++;
                        this._currentLabelLength = 0;
                    }
                    if (this._currentLabelLength >= 64) {
                        return ReaderNextState.InvalidDomainName;
                    }
                }
            } else if (this._seenBracket && ((CharUtils.isHex(read) || read == ':' || read == '[' || read == ']' || read == '%') && !this._seenCompleteBracketSet)) {
                if (read == '%') {
                    this._zoneIndex = true;
                } else if (read == ':') {
                    this._currentLabelLength = 0;
                } else {
                    if (read == '[') {
                        this._reader.goBack();
                        return ReaderNextState.InvalidDomainName;
                    }
                    if (read == ']') {
                        this._seenCompleteBracketSet = true;
                        this._zoneIndex = false;
                    } else {
                        this._currentLabelLength++;
                    }
                }
                this._numeric = false;
                this._buffer.append(read);
            } else if (CharUtils.isAlphaNumeric(read) || read == '-' || read >= 192) {
                if (this._seenCompleteBracketSet) {
                    this._reader.goBack();
                    z = true;
                } else {
                    if (read != 'x' && read != 'X' && !CharUtils.isNumeric(read)) {
                        this._numeric = false;
                    }
                    this._buffer.append(read);
                    this._currentLabelLength++;
                    this._topLevelLength = this._currentLabelLength;
                }
            } else if (read == '[' && !this._seenBracket) {
                this._seenBracket = true;
                this._numeric = false;
                this._buffer.append(read);
            } else if (read == '[' && this._seenCompleteBracketSet) {
                this._reader.goBack();
                z = true;
            } else if (read == '%' && this._reader.canReadChars(2) && CharUtils.isHex(this._reader.peekChar(0)) && CharUtils.isHex(this._reader.peekChar(1))) {
                this._buffer.append(read);
                this._buffer.append(this._reader.read());
                this._buffer.append(this._reader.read());
                this._currentLabelLength += 3;
                this._topLevelLength = this._currentLabelLength;
            } else {
                this._characterHandler.addCharacter(read);
                z = true;
            }
        }
        return checkDomainNameValid(ReaderNextState.ValidDomainName, null);
    }

    /* JADX WARN: Code restructure failed: missing block: B:4:0x001b, code lost:
    
        if (r0.substring(r0.length() - 3).equalsIgnoreCase("%2e") != false) goto L8;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    private com.linkedin.urls.detection.DomainNameReader.ReaderNextState checkDomainNameValid(com.linkedin.urls.detection.DomainNameReader.ReaderNextState r8, java.lang.Character r9) {
        /*
            r7 = this;
            java.lang.StringBuilder r0 = r7._buffer
            int r0 = r0.length()
            r1 = 3
            r2 = 1
            if (r0 <= r1) goto L1e
            java.lang.StringBuilder r0 = r7._buffer
            int r3 = r0.length()
            int r3 = r3 - r1
            java.lang.String r0 = r0.substring(r3)
            java.lang.String r3 = "%2e"
            boolean r0 = r0.equalsIgnoreCase(r3)
            if (r0 == 0) goto L1e
            goto L1f
        L1e:
            r1 = 1
        L1f:
            java.lang.StringBuilder r0 = r7._buffer
            int r0 = r0.length()
            int r3 = r7._startDomainName
            int r0 = r0 - r3
            int r3 = r7._currentLabelLength
            r4 = 0
            if (r3 <= 0) goto L2e
            goto L2f
        L2e:
            r1 = 0
        L2f:
            int r0 = r0 + r1
            int r1 = r7._dots
            int r3 = r7._currentLabelLength
            if (r3 <= 0) goto L38
            r3 = 1
            goto L39
        L38:
            r3 = 0
        L39:
            int r1 = r1 + r3
            r3 = 255(0xff, float:3.57E-43)
            if (r0 >= r3) goto Lc2
            r0 = 127(0x7f, float:1.78E-43)
            if (r1 <= r0) goto L44
            goto Lc2
        L44:
            boolean r0 = r7._numeric
            if (r0 == 0) goto L59
            java.lang.StringBuilder r0 = r7._buffer
            int r1 = r7._startDomainName
            java.lang.String r0 = r0.substring(r1)
            java.lang.String r0 = r0.toLowerCase()
            boolean r4 = r7.isValidIpv4(r0)
            goto Lc2
        L59:
            boolean r0 = r7._seenBracket
            if (r0 == 0) goto L6e
            java.lang.StringBuilder r0 = r7._buffer
            int r1 = r7._startDomainName
            java.lang.String r0 = r0.substring(r1)
            java.lang.String r0 = r0.toLowerCase()
            boolean r4 = r7.isValidIpv6(r0)
            goto Lc2
        L6e:
            int r0 = r7._currentLabelLength
            r1 = 2
            if (r0 <= 0) goto L77
            int r0 = r7._dots
            if (r0 >= r2) goto L8d
        L77:
            int r0 = r7._dots
            if (r0 < r1) goto L7f
            int r0 = r7._currentLabelLength
            if (r0 == 0) goto L8d
        L7f:
            com.linkedin.urls.detection.UrlDetectorOptions r0 = r7._options
            com.linkedin.urls.detection.UrlDetectorOptions r3 = com.linkedin.urls.detection.UrlDetectorOptions.ALLOW_SINGLE_LEVEL_DOMAIN
            boolean r0 = r0.hasFlag(r3)
            if (r0 == 0) goto Lc2
            int r0 = r7._dots
            if (r0 != 0) goto Lc2
        L8d:
            java.lang.StringBuilder r0 = r7._buffer
            int r0 = r0.length()
            int r3 = r7._topLevelLength
            int r0 = r0 - r3
            int r3 = r7._currentLabelLength
            if (r3 != 0) goto L9c
            int r0 = r0 + (-1)
        L9c:
            int r0 = java.lang.Math.max(r0, r4)
            java.lang.StringBuilder r3 = r7._buffer
            r5 = 4
            int r6 = r3.length()
            int r6 = r6 - r0
            int r5 = java.lang.Math.min(r5, r6)
            int r5 = r5 + r0
            java.lang.String r0 = r3.substring(r0, r5)
            java.lang.String r3 = "xn--"
            boolean r0 = r0.equalsIgnoreCase(r3)
            if (r0 != 0) goto Lc1
            int r0 = r7._topLevelLength
            if (r0 < r1) goto Lc2
            r1 = 22
            if (r0 > r1) goto Lc2
        Lc1:
            r4 = 1
        Lc2:
            if (r4 == 0) goto Lcc
            if (r9 == 0) goto Lcb
            java.lang.StringBuilder r0 = r7._buffer
            r0.append(r9)
        Lcb:
            return r8
        Lcc:
            com.linkedin.urls.detection.InputTextReader r8 = r7._reader
            r8.goBack()
            com.linkedin.urls.detection.DomainNameReader$ReaderNextState r8 = com.linkedin.urls.detection.DomainNameReader.ReaderNextState.InvalidDomainName
            return r8
        */
        throw new UnsupportedOperationException("Method not decompiled: com.linkedin.urls.detection.DomainNameReader.checkDomainNameValid(com.linkedin.urls.detection.DomainNameReader$ReaderNextState, java.lang.Character):com.linkedin.urls.detection.DomainNameReader$ReaderNextState");
    }

    private boolean isValidIpv4(String str) {
        long parseLong;
        int i;
        Integer valueOf;
        if (str.length() <= 0) {
            return false;
        }
        int i2 = this._dots;
        if (i2 == 0) {
            try {
                if (str.length() > 2 && str.charAt(0) == '0' && str.charAt(1) == 'x') {
                    parseLong = Long.parseLong(str.substring(2), 16);
                } else if (str.charAt(0) == '0') {
                    parseLong = Long.parseLong(str.substring(1), 8);
                } else {
                    parseLong = Long.parseLong(str);
                }
                return parseLong <= 4294967295L && parseLong >= 16843008;
            } catch (NumberFormatException unused) {
                return false;
            }
        }
        if (i2 != 3) {
            return false;
        }
        String[] splitByDot = CharUtils.splitByDot(str);
        boolean z = true;
        for (int i3 = 0; i3 < splitByDot.length && z; i3++) {
            String str2 = splitByDot[i3];
            if (str2.length() > 0) {
                if (str2.length() > 2 && str2.charAt(0) == '0' && str2.charAt(1) == 'x') {
                    str2 = str2.substring(2);
                    i = 16;
                } else if (str2.charAt(0) == '0') {
                    str2 = str2.substring(1);
                    i = 8;
                } else {
                    i = 10;
                }
                if (str2.length() == 0) {
                    valueOf = 0;
                } else {
                    try {
                        valueOf = Integer.valueOf(Integer.parseInt(str2, i));
                    } catch (NumberFormatException unused2) {
                        return false;
                    }
                }
                if (valueOf.intValue() < 0 || valueOf.intValue() > 255) {
                    z = false;
                }
            } else {
                z = false;
            }
        }
        return z;
    }

    /* JADX WARN: Removed duplicated region for block: B:32:0x00e3  */
    /* JADX WARN: Removed duplicated region for block: B:37:0x00f2 A[ADDED_TO_REGION, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    private boolean isValidIpv6(java.lang.String r17) {
        /*
            Method dump skipped, instructions count: 258
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: com.linkedin.urls.detection.DomainNameReader.isValidIpv6(java.lang.String):boolean");
    }
}
