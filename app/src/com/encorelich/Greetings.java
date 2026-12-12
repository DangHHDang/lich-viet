package com.encorelich;

import java.util.List;

/**
 * The line of good wishes in the morning note: a greeting for the holiday, a wish for the lunar 1st or 15th, or
 * else a few words to start the day well. Chosen by day, so the same day always gets the same line. Pure Java.
 */
final class Greetings {
    private Greetings() { }

    /** Holiday name (as in Days.HOLIDAYS, plus Giao thừa) and its greeting. */
    private static final String[][] HOLIDAY = {
            {"Tết Dương lịch", "Chúc mừng năm mới! Chúc bạn một năm khỏe mạnh, bình an và thành công."},
            {"Lễ Tình nhân", "Chúc bạn một ngày Valentine ngọt ngào bên người thương."},
            {"Quốc tế Phụ nữ", "Chúc một nửa thế giới luôn xinh đẹp, hạnh phúc và được yêu thương."},
            {"Giải phóng miền Nam", "Mừng ngày thống nhất đất nước 30/4. Chúc bạn kỳ nghỉ vui vẻ, an toàn."},
            {"Quốc tế Lao động", "Chúc mừng ngày Quốc tế Lao động! Nghỉ ngơi thật tốt để nạp đầy năng lượng."},
            {"Quốc tế Thiếu nhi", "Chúc các bạn nhỏ luôn vui tươi, chăm ngoan, và người lớn giữ mãi trái tim trẻ thơ."},
            {"Quốc khánh", "Mừng Quốc khánh 2/9! Chúc bạn kỳ nghỉ lễ thật vui và ý nghĩa."},
            {"Phụ nữ Việt Nam", "Chúc những người phụ nữ Việt Nam luôn rạng rỡ, hạnh phúc và được yêu thương."},
            {"Nhà giáo Việt Nam", "Tri ân thầy cô nhân ngày 20/11. Chúc thầy cô luôn mạnh khỏe và vững nghề."},
            {"Đêm Giáng sinh", "Chúc bạn một đêm Giáng sinh an lành và ấm áp."},
            {"Giáng sinh", "Merry Christmas! Chúc bạn Giáng sinh an lành, ấm áp bên người thân."},
            {"Ông Công ông Táo", "Tiễn ông Công ông Táo về trời. Chúc gia đình bạn một năm mới đủ đầy, ấm no."},
            {"Giao thừa", "Giao thừa đã đến. Chúc bạn khép lại năm cũ trọn vẹn, đón năm mới an khang."},
            {"Tết Nguyên đán", "Chúc mừng năm mới! An khang thịnh vượng, vạn sự như ý."},
            {"Mùng 2 Tết", "Mùng 2 Tết, chúc bạn sum vầy bên gia đình, tiếng cười rộn rã."},
            {"Mùng 3 Tết", "Mùng 3 Tết, chúc bạn một năm học hành, công việc hanh thông."},
            {"Rằm tháng Giêng", "Rằm tháng Giêng, chúc bạn cả năm bình an, mọi điều như ý."},
            {"Giỗ Tổ Hùng Vương", "“Dù ai đi ngược về xuôi, nhớ ngày Giỗ Tổ mùng mười tháng ba.”"},
            {"Lễ Phật đản", "Mùa Phật đản, chúc bạn tâm an, trí sáng, mọi sự an lành."},
            {"Tết Đoan ngọ", "Tết Đoan ngọ, chúc cả nhà mạnh khỏe, xua tan mọi điều không may."},
            {"Lễ Vu Lan", "Mùa Vu Lan báo hiếu, hãy dành cho cha mẹ một lời yêu thương hôm nay."},
            {"Tết Trung thu", "Trung thu vui vẻ! Chúc gia đình bạn sum vầy, đoàn viên."},
    };

    private static final String[] FIRST = {
            "Mùng 1 đầu tháng, chúc bạn một tháng mới bình an và may mắn.",
            "Ngày đầu tháng âm lịch, chúc mọi việc khởi đầu thuận lợi, hanh thông.",
            "Mùng 1 an lành, chúc bạn và gia đình một tháng nhiều niềm vui.",
    };

    private static final String[] FULL_MOON = {
            "Ngày rằm an lành, chúc bạn tâm thảnh thơi, gia đạo bình yên.",
            "Trăng rằm tròn đầy, chúc mọi điều tốt đẹp đến với bạn.",
            "Ngày rằm, chúc bạn bình an và đủ đầy.",
    };

    private static final String[] DAILY = {
            "Mỗi sáng là một cơ hội mới. Hãy làm hôm nay tốt hơn hôm qua.",
            "Không có việc gì khó, chỉ sợ lòng không bền.",
            "Bắt đầu từ việc nhỏ, kiên trì mỗi ngày, thành quả sẽ đến.",
            "Hãy mỉm cười, ngày mới sẽ mỉm cười lại với bạn.",
            "Có công mài sắt, có ngày nên kim.",
            "Hôm nay là món quà, hãy sống thật trọn vẹn.",
            "Đi chậm cũng được, miễn là đừng dừng lại.",
            "Làm việc chăm chỉ trong im lặng, để thành công lên tiếng.",
            "Mỗi bước nhỏ hôm nay là nền móng cho ngày mai.",
            "Hãy biết ơn những điều nhỏ bé quanh mình.",
            "Sức khỏe là vàng: nhớ uống đủ nước và nghỉ ngơi nhé.",
            "Tự tin lên, bạn làm được nhiều hơn bạn nghĩ.",
            "Đừng so mình với người khác, hãy so với chính mình hôm qua.",
            "Việc hôm nay chớ để ngày mai.",
            "Chúc bạn một ngày làm việc hiệu quả và nhiều niềm vui.",
            "Tâm an thì việc gì cũng nhẹ nhàng.",
            "Gieo suy nghĩ tích cực, gặt một ngày tươi đẹp.",
            "Kiên nhẫn là chìa khóa của mọi thành công.",
            "Hãy dành vài phút hôm nay cho người bạn thương.",
            "Ngày mới, năng lượng mới, cơ hội mới.",
            "Thành công không phải đích đến, mà là cả hành trình.",
            "Ai cũng có thể bắt đầu lại, bất cứ lúc nào.",
            "Hãy là phiên bản tốt nhất của chính mình.",
            "Một nụ cười bằng mười thang thuốc bổ.",
            "Cố gắng hôm nay, nhẹ nhàng ngày mai.",
            "Nước chảy đá mòn.",
            "Chúc bạn một ngày an yên và trọn vẹn.",
            "Thất bại là mẹ thành công.",
    };

    /** The line for this day: the first holiday that has a greeting, else the lunar 1st or 15th, else a daily one. */
    static String forDay(int jd, List<String> holidays, Lunar.Date l) {
        for (String h : holidays) {
            for (String[] g : HOLIDAY) if (g[0].equals(h)) return g[1];
        }
        if (!l.leap && l.day == 1) return FIRST[jd % FIRST.length];
        if (l.day == 15) return FULL_MOON[jd % FULL_MOON.length];
        return DAILY[jd % DAILY.length];
    }
}
