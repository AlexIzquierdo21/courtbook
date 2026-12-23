package com.alexizquierdo.courtbook.club.application.port.in;

import com.alexizquierdo.courtbook.club.domain.valueobject.OpeningHours;
import com.alexizquierdo.courtbook.club.domain.valueobject.PeakWindow;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;

import java.util.List;

public record CreateClubCommand(UserId requesterId, String name, String address,
                                OpeningHours openingHours, List<PeakWindow> peakWindows) {
}
