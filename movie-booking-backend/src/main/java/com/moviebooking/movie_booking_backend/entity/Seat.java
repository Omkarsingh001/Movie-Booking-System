package com.moviebooking.movie_booking_backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "seats",uniqueConstraints = @UniqueConstraint(columnNames = {"screen_id","row_label","seat_number"}))
@Getter
@Setter
@NoArgsConstructor
public class Seat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="row_label",nullable = false,length = 2)
    private String rowLabel;

    @Column(name = "seat_number",nullable = false)
    private Integer seatNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SeatType seatType;

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "screen_id")
    private Screen screen;
}
